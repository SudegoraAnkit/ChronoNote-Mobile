package com.ankitsudegora.rozmora.ui.screens

import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ankitsudegora.rozmora.data.db.entities.Habit
import com.ankitsudegora.rozmora.data.db.entities.Task
import com.ankitsudegora.feature.rozmoragrid.RozmoraGrid
import com.ankitsudegora.rozmora.presentation.AdaptiveState
import com.ankitsudegora.rozmora.presentation.RozmoraViewModel
import com.ankitsudegora.rozmora.service.FocusService
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun DashboardScreen(viewModel: RozmoraViewModel) {
    val state by viewModel.uiState.collectAsState()
    val focusState by viewModel.focusServiceState.collectAsState()
    val context = LocalContext.current

    var showVoiceDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Rozmora",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        fontFamily = FontFamily.Serif,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "PERSONAL DIARY & TO-DO",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        fontWeight = FontWeight.Bold,
                        fontSize = 9.sp,
                        letterSpacing = 1.sp
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "100% Private & Offline",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "100% PRIVATE & OFFLINE",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 8.dp
            ) {
                listOf(
                    Triple("Home", Icons.Default.Home, "Home"),
                    Triple("Timer", Icons.Default.PlayArrow, "Focus"),
                    Triple("Tracker", Icons.Default.DateRange, "Tracker"),
                    Triple("Settings", Icons.Default.Settings, "Settings")
                ).forEach { (tab, icon, label) ->
                    val isSel = state.currentTab == tab
                    NavigationBarItem(
                        selected = isSel,
                        onClick = { viewModel.selectTab(tab) },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }
        },
        floatingActionButton = {
            // Speech Button (Zero-Text voice trigger)
            FloatingActionButton(
                onClick = { showVoiceDialog = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow, // Microphone or Play indicator
                    contentDescription = "Voice Task / Habit Trigger",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (state.currentTab) {
                "Home" -> HomeView(viewModel = viewModel, state = state, focusState = focusState)
                "Timer" -> FocusTimerView(viewModel = viewModel, state = state, focusState = focusState)
                "Tracker" -> TrackerView(viewModel = viewModel, state = state)
                "Settings" -> SettingsView(viewModel = viewModel, context = context)
            }
        }
    }

    if (showVoiceDialog) {
        VoiceParserDialog(
            onDismiss = { showVoiceDialog = false },
            onConfirm = { viewModel.parseAndProcessVoiceInput(it) }
        )
    }
}

@Composable
fun HomeView(
    viewModel: RozmoraViewModel,
    state: com.ankitsudegora.rozmora.presentation.RozmoraUiState,
    focusState: FocusService.ServiceState
) {
    val adaptiveState = viewModel.getCurrentAdaptiveState()
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var showCreateHabitDialog by remember { mutableStateOf(false) }
    var quickTaskTitle by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Dynamic Adaptive State Header Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = when (adaptiveState) {
                        AdaptiveState.Morning -> Color(0xFFE0F2F1) // Teal light
                        AdaptiveState.Work -> Color(0xFFFFF3E0) // Orange light
                        AdaptiveState.Evening -> Color(0xFFEDE7F6) // Purple light
                    }
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = when (adaptiveState) {
                            AdaptiveState.Morning -> "☀️ Morning Routine Mode"
                            AdaptiveState.Work -> "💼 Work & Study Mode"
                            AdaptiveState.Evening -> "🌙 Evening Reflection & Resist Mode"
                        },
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = when (adaptiveState) {
                            AdaptiveState.Morning -> Color(0xFF00796B)
                            AdaptiveState.Work -> Color(0xFFE65100)
                            AdaptiveState.Evening -> Color(0xFF512DA8)
                        }
                    )
                    Text(
                        text = when (adaptiveState) {
                            AdaptiveState.Morning -> "Focus on routine daily habits to build streak momentum."
                            AdaptiveState.Work -> "Accomplish your study checklists and start Pomodoro timers."
                            AdaptiveState.Evening -> "Resist bad habits, log lapses, and clear focus sessions."
                        },
                        fontSize = 12.sp,
                        color = Color.Black.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // Onboarding Value Card (Why Rozmora)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(24.dp)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Why Rozmora?",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        text = "Rozmora keeps your personal data completely private on this device. Create tasks, track habits, set timers, and build consistency.",
                        fontSize = 11.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Feature rendering based on State
        when (adaptiveState) {
            AdaptiveState.Morning -> {
                // Morning view focuses on Good Habits
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Good Habits checklist", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showCreateHabitDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF00796B))
                        ) {
                            Text("New Habit", fontSize = 11.sp)
                        }
                    }
                }

                val goodHabits = state.habits.filter { it.isGoodHabit }
                if (goodHabits.isEmpty()) {
                    item {
                        Text("No positive habits configured. Add one to begin!", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                } else {
                    items(goodHabits) { habit ->
                        HabitChecklistCard(habit = habit, state = state, viewModel = viewModel)
                    }
                }
            }

            AdaptiveState.Work -> {
                // Work mode focuses on To-Dos and timers
                item {
                    Text("Add Quick Task", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }

                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier.padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = quickTaskTitle,
                                onValueChange = { quickTaskTitle = it },
                                placeholder = { Text("Add a quick task...", fontSize = 14.sp) },
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                singleLine = true
                            )
                            IconButton(
                                onClick = {
                                    if (quickTaskTitle.isNotBlank()) {
                                        viewModel.createTask(title = quickTaskTitle, description = "", parentTaskId = null, isProject = false, estimatedMinutes = 25)
                                        quickTaskTitle = ""
                                    }
                                },
                                enabled = quickTaskTitle.isNotBlank()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = "Quick Add",
                                    tint = if (quickTaskTitle.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Your Tasks", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showCreateTaskDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Full Dialog", fontSize = 11.sp)
                        }
                    }
                }

                val topTasks = state.tasks.filter { it.parentTaskId == null }
                if (topTasks.isEmpty()) {
                    item {
                        Text("No active tasks in database. Type above to add one!", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                } else {
                    items(topTasks) { task ->
                        TaskChecklistCard(task = task, allTasks = state.tasks, viewModel = viewModel)
                    }
                }
            }

            AdaptiveState.Evening -> {
                // Evening focuses on Bad Habits resist/urge logging
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Resist Bad Habits", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Button(
                            onClick = { showCreateHabitDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
                        ) {
                            Text("Add Bad Habit", fontSize = 11.sp)
                        }
                    }
                }

                val badHabits = state.habits.filter { !it.isGoodHabit }
                if (badHabits.isEmpty()) {
                    item {
                        Text("No bad habits configured. Good job!", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                    }
                } else {
                    items(badHabits) { habit ->
                        BadHabitTrackerCard(habit = habit, state = state, viewModel = viewModel)
                    }
                }
            }
        }
    }

    if (showCreateTaskDialog) {
        CreateTaskDialog(
            activeTasks = state.tasks,
            onDismiss = { showCreateTaskDialog = false },
            onConfirm = { title, desc, parentId, isProj, estMin ->
                viewModel.createTask(title, desc, parentId, isProj, estMin)
                showCreateTaskDialog = false
            }
        )
    }

    if (showCreateHabitDialog) {
        CreateHabitDialog(
            onDismiss = { showCreateHabitDialog = false },
            onConfirm = { title, desc, isGood, target ->
                viewModel.createHabit(title, desc, isGood, target)
                showCreateHabitDialog = false
            }
        )
    }
}

@Composable
fun FocusTimerView(
    viewModel: RozmoraViewModel,
    state: com.ankitsudegora.rozmora.presentation.RozmoraUiState,
    focusState: FocusService.ServiceState
) {
    val context = LocalContext.current
    var focusDurationMin by remember { mutableStateOf("25") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "FOCUS TIMER",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(16.dp))

                // TIMER VISUAL RING
                val durationRem = focusState.secondsRemaining
                val totalSec = focusState.totalSessionSeconds
                val progressFraction = if (totalSec > 0) durationRem.toFloat() / totalSec else 1f
                val minStr = String.format("%02d", durationRem / 60)
                val secStr = String.format("%02d", durationRem % 60)

                Box(
                    modifier = Modifier.size(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.primaryContainer
                    val progressColor = MaterialTheme.colorScheme.primary

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(color = trackColor, radius = this.size.width / 2.1f, style = Stroke(width = 12.dp.toPx()))
                        drawArc(
                            color = progressColor,
                            startAngle = -90f,
                            sweepAngle = progressFraction * 360f,
                            useCenter = false,
                            topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                            size = Size(this.size.width - 16.dp.toPx(), this.size.height - 16.dp.toPx()),
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$minStr:$secStr", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Black, fontSize = 38.sp)
                        Text(if (focusState.isRunning) "TIMER RUNNING" else "READY TO START", color = MaterialTheme.colorScheme.secondary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Select Task to link timer
                Text("Select Task to Track (Optional):", color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    items(state.tasks.filter { !it.isCompleted }) { task ->
                        val isSelected = state.selectedTaskForFocus?.id == task.id
                        Card(
                            modifier = Modifier
                                .clickable { viewModel.selectFocusTask(if (isSelected) null else task) }
                                .border(1.dp, if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)),
                            colors = CardDefaults.cardColors(containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                task.title,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // FOCUS SOUNDS SELECTOR
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Focus Sounds", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Relaxing background sound options to help you focus.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Pair("SILENT", "No Sound"),
                        Pair("WHITE_NOISE", "Rain"),
                        Pair("BINAURAL", "Study Waves")
                    ).forEach { (type, label) ->
                        val isSel = focusState.audioType == type
                        Button(
                            onClick = { viewModel.changeFocusAudio(context, type) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSel) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = if (isSel) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(label, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Control buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = focusDurationMin,
                onValueChange = { focusDurationMin = it },
                label = { Text("Minutes", fontSize = 10.dp.value.sp) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(90.dp),
                shape = RoundedCornerShape(12.dp)
            )

            if (focusState.isRunning) {
                Button(
                    onClick = { viewModel.pausePomodoro(context) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Pause Timer", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Button(
                    onClick = { viewModel.stopPomodoro(context) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Complete & Save", fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else {
                Button(
                    onClick = {
                        val duration = focusDurationMin.toIntOrNull() ?: 25
                        viewModel.startPomodoro(
                            context,
                            state.selectedTaskForFocus?.id,
                            state.selectedTaskForFocus?.title ?: "General Study & Work",
                            duration
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Start Timer", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

@Composable
fun TrackerView(
    viewModel: RozmoraViewModel,
    state: com.ankitsudegora.rozmora.presentation.RozmoraUiState
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Rozmora Grid Custom Canvas
        RozmoraGrid(days = state.gridDays)

        // Time log listing
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Focus Logs", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(8.dp))

                if (state.timeLogs.isEmpty()) {
                    Text("No logs recorded yet.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val fmt = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
                    state.timeLogs.take(10).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Focus Block", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("${log.durationMillis / 60000} mins (${fmt.format(Date(log.startTimeMillis))})", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsView(
    viewModel: RozmoraViewModel,
    context: Context
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Compliance & Privacy", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Under the Digital Personal Data Protection Act (DPDPA) of India, you hold complete ownership of your data. The data stored inside this application resides fully on your device SQLite Storage.",
                    fontSize = 11.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Button(
            onClick = { viewModel.purgeAllUserData(context) },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text("Purge All My Data (Right to be Forgotten)", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun HabitChecklistCard(
    habit: Habit,
    state: com.ankitsudegora.rozmora.presentation.RozmoraUiState,
    viewModel: RozmoraViewModel
) {
    val normalizedToday = viewModel.getNormalizedDayMillis(System.currentTimeMillis())
    val todayLog = state.habitLogs.find {
        it.habitId == habit.id && viewModel.getNormalizedDayMillis(it.dateTimestampMillis) == normalizedToday
    }
    val isCompleted = todayLog?.isCompleted ?: false

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = isCompleted,
                onCheckedChange = { viewModel.logHabitAction(habit.id, isGoodHabit = true, isCompleted = it) },
                colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2E7D32))
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = habit.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    textDecoration = if (isCompleted) TextDecoration.LineThrough else null
                )
                if (habit.description.isNotBlank()) {
                    Text(habit.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = { viewModel.deleteHabit(habit) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun BadHabitTrackerCard(
    habit: Habit,
    state: com.ankitsudegora.rozmora.presentation.RozmoraUiState,
    viewModel: RozmoraViewModel
) {
    val normalizedToday = viewModel.getNormalizedDayMillis(System.currentTimeMillis())
    val todayLog = state.habitLogs.find {
        it.habitId == habit.id && viewModel.getNormalizedDayMillis(it.dateTimestampMillis) == normalizedToday
    }
    val isResisted = todayLog?.isResisted ?: false
    val isLapsed = todayLog?.isLapsed ?: false

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = habit.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            if (habit.description.isNotBlank()) {
                Text(habit.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { viewModel.logHabitAction(habit.id, isGoodHabit = false, isCompleted = false, isResisted = true, isLapsed = false) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isResisted) Color(0xFF2E7D32) else MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("I Resisted", fontSize = 10.sp, color = if (isResisted) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Button(
                    onClick = { viewModel.logHabitAction(habit.id, isGoodHabit = false, isCompleted = false, isResisted = false, isLapsed = true) },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isLapsed) Color(0xFFC62828) else MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("I Lapsed", fontSize = 10.sp, color = if (isLapsed) Color.White else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun TaskChecklistCard(
    task: Task,
    allTasks: List<Task>,
    viewModel: RozmoraViewModel
) {
    val subtasks = allTasks.filter { it.parentTaskId == task.id }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f), RoundedCornerShape(12.dp)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = task.isCompleted,
                    onCheckedChange = { viewModel.updateTaskCompletion(task, it) },
                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF2E7D32))
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = task.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textDecoration = if (task.isCompleted) TextDecoration.LineThrough else null
                    )
                }
                IconButton(onClick = { viewModel.deleteTask(task) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                }
            }
            if (subtasks.isNotEmpty()) {
                subtasks.forEach { sub ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = sub.isCompleted,
                            onCheckedChange = { viewModel.updateTaskCompletion(sub, it) },
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(sub.title, fontSize = 12.sp, textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null)
                    }
                }
            }
        }
    }
}

@Composable
fun CreateTaskDialog(
    activeTasks: List<Task>,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, parentTaskId: Long?, isProject: Boolean, estimatedMinutes: Long) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var parentTaskId by remember { mutableStateOf<Long?>(null) }
    var isProject by remember { mutableStateOf(false) }
    var estimatedMinutes by remember { mutableStateOf("60") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create New Task", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Task Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = estimatedMinutes,
                    onValueChange = { estimatedMinutes = it },
                    label = { Text("Estimated Time (in Minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onConfirm(title, desc, parentTaskId, isProject, estimatedMinutes.toLongOrNull() ?: 60L) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreateHabitDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, isGoodHabit: Boolean, targetDays: Int) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var isGoodHabit by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Create Habit", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Habit Name") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = isGoodHabit, onClick = { isGoodHabit = true })
                    Text("Good Habit to Build")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(selected = !isGoodHabit, onClick = { isGoodHabit = false })
                    Text("Bad Habit to Avoid")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (title.isNotBlank()) onConfirm(title, desc, isGoodHabit, 7) },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
            ) {
                Text("Save", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun VoiceParserDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var textInput by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Simulate Voice Input", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Placeholder: \"What is on your mind today?\" / \"आज क्या करना है?\"",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Examples:\n- \"roz subah yoga karna hai\" (creates a habit)\n- \"finish assignment at 5 PM\" (creates task at 17:00)\n- \"quit smoking every day\" (creates bad habit to resist)",
                    fontSize = 10.sp,
                    lineHeight = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = textInput,
                    onValueChange = { textInput = it },
                    placeholder = { Text("Speak or type here...") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(textInput)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32))
            ) {
                Text("Send", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
