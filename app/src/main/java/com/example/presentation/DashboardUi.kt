package com.example.presentation

import android.widget.Space
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.db.entities.Note
import com.example.data.db.entities.NoteVersion
import com.example.data.db.entities.Tag
import com.example.data.db.entities.Task
import com.example.domain.diff.DiffOp
import com.example.service.FocusService
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

// --- THEME PALETTE (M3 Editorial Aesthetic) ---
val ObsidianBg = Color(0xFFFFFBFE)      // Light paper background
val SurfaceSlate = Color(0xFFFFFFFF)    // Pure white cards & containers
val CardBorderColor = Color(0xFFCAC4D0) // Muted elegant warm-gray borders
val AccentYCOrange = Color(0xFF6750A4)  // Authentic M3 Editorial Purple primary
val NeonEmerald = Color(0xFF0D5E34)     // Rich, visible Dark Green for success rates
val ElectricBlue = Color(0xFF625B71)    // Secondary purplish-slate
val CharcoalGray = Color(0xFFF3F0F5)    // Neutral light backgrounds for inputs/heatmaps
val MutedText = Color(0xFF49454F)       // Secondary elegant charcoal grey for subtitles
val DarkText = Color(0xFF1C1B1F)        // Primary strong editorial text color

@Composable
fun ChronoNoteDashboard(viewModel: ChronoNoteViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val focusState by viewModel.focusServiceState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Flash/Feedback message display
    LaunchedEffect(state.feedbackMessage) {
        state.feedbackMessage?.let {
            // Can show a toast or custom notification
            delay(3000L)
            viewModel.setFeedback(null)
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = CharcoalGray,
                tonalElevation = 8.dp,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                NavigationBarItem(
                    selected = state.activeTab == AppTab.Dashboard,
                    onClick = { viewModel.selectTab(AppTab.Dashboard) },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                    label = { Text("Hub", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1D192B),
                        selectedTextColor = Color(0xFF1D192B),
                        indicatorColor = Color(0xFFE8DEF8),
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText
                    )
                )

                NavigationBarItem(
                    selected = state.activeTab == AppTab.Notes,
                    onClick = { viewModel.selectTab(AppTab.Notes) },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Wiki Notes") },
                    label = { Text("Notes", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1D192B),
                        selectedTextColor = Color(0xFF1D192B),
                        indicatorColor = Color(0xFFE8DEF8),
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText
                    )
                )

                NavigationBarItem(
                    selected = state.activeTab == AppTab.Focus,
                    onClick = { viewModel.selectTab(AppTab.Focus) },
                    icon = { Icon(Icons.Default.PlayArrow, contentDescription = "Focus Zone") },
                    label = { Text("Focus", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1D192B),
                        selectedTextColor = Color(0xFF1D192B),
                        indicatorColor = Color(0xFFE8DEF8),
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText
                    )
                )

                NavigationBarItem(
                    selected = state.activeTab == AppTab.Heatmap,
                    onClick = { viewModel.selectTab(AppTab.Heatmap) },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Analytics") },
                    label = { Text("Metrics", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1D192B),
                        selectedTextColor = Color(0xFF1D192B),
                        indicatorColor = Color(0xFFE8DEF8),
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText
                    )
                )

                NavigationBarItem(
                    selected = state.activeTab == AppTab.Trash,
                    onClick = { viewModel.selectTab(AppTab.Trash) },
                    icon = { Icon(Icons.Default.Delete, contentDescription = "Trash Box") },
                    label = { Text("Trash", fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1D192B),
                        selectedTextColor = Color(0xFF1D192B),
                        indicatorColor = Color(0xFFE8DEF8),
                        unselectedIconColor = MutedText,
                        unselectedTextColor = MutedText
                    )
                )
            }
        },
        containerColor = ObsidianBg
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // PREMIUM GRADIENT HEADER
                HeaderBar(state = state)

                Divider(color = CardBorderColor, thickness = 1.dp)

                // BODY DISPLAY BASED ON TAB
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    when (state.activeTab) {
                        AppTab.Dashboard -> MainDashboardView(state = state, focusState = focusState, viewModel = viewModel)
                        AppTab.Notes -> NotesWikiView(state = state, viewModel = viewModel)
                        AppTab.Focus -> FocusZoneView(state = state, focusState = focusState, viewModel = viewModel)
                        AppTab.Heatmap -> MetricsView(state = state, viewModel = viewModel)
                        AppTab.Trash -> TrashRepoView(state = state, viewModel = viewModel)
                    }
                }
            }

            // FEEDBACK NOTIFICATION SLEEVE
            AnimatedVisibility(
                visible = state.feedbackMessage != null,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 16.dp)
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = AccentYCOrange),
                    shape = RoundedCornerShape(24.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    modifier = Modifier.padding(horizontal = 24.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Star, contentDescription = "Notification", tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = state.feedbackMessage ?: "",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

// Modifier hack extension for quick compilation safety
fun Modifier.fillsome() = this.fillMaxWidth()

@Composable
fun HeaderBar(state: MainUiState) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(style = SpanStyle(color = DarkText, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("Chrono")
                        }
                        withStyle(style = SpanStyle(color = AccentYCOrange, fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold)) {
                            append("Note")
                        }
                    },
                    fontSize = 24.sp,
                    letterSpacing = (-0.5).sp
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "YC DEMO EDITION • OFFLINE-FIRST ENGINE",
                color = MutedText.copy(alpha = 0.8f),
                fontWeight = FontWeight.Bold,
                fontSize = 10.sp,
                letterSpacing = 1.sp
            )
        }

        Surface(
            color = Color(0xFFEADDFF),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Synced Icon",
                    tint = Color(0xFF21005D),
                    modifier = Modifier.size(12.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "LOCAL SECURE",
                    color = Color(0xFF21005D),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}

// --- TAB 1: HUB / DASHBOARD SCREEN ---
@Composable
fun MainDashboardView(state: MainUiState, focusState: FocusService.ServiceState, viewModel: ChronoNoteViewModel) {
    var showCreateTaskDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // TOP METRIC PROGRESS WHEEL WIDGET
        item {
            ProgressWheelWidget(state = state)
        }

        // QUICK ACTION BAR
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = { showCreateTaskDialog = true },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Task")
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Task", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { viewModel.selectTab(AppTab.Notes) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = SurfaceSlate),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorderColor)
                ) {
                    Icon(Icons.Default.Create, contentDescription = "Add Note", tint = AccentYCOrange)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Write Note", color = AccentYCOrange, fontWeight = FontWeight.Bold)
                }
            }
        }

        // CO-BIND FOCUS SESSION PREVIEW
        if (focusState.isRunning) {
            item {
                ActiveFocusRibbon(focusState = focusState, viewModel = viewModel)
            }
        }

        // PROJECTS AND HIERARCHICAL TASK CHECKLIST (Step 4 Requirement)
        item {
            Text(
                text = "Hierarchical Checklist",
                color = DarkText,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }

        val projects = state.tasks.filter { it.isProject && it.parentTaskId == null }
        if (projects.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(SurfaceSlate)
                        .border(1.dp, CardBorderColor, RoundedCornerShape(16.dp))
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.List, contentDescription = "No tasks", tint = MutedText, modifier = Modifier.size(36.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("No projects or tasks in database.", color = MutedText, fontSize = 13.sp)
                        Text("Snapshot or add a new parent task to initiate workflow.", color = MutedText, fontSize = 11.sp)
                    }
                }
            }
        } else {
            items(projects) { project ->
                ProjectHierarchyCard(project = project, allTasks = state.tasks, viewModel = viewModel)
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
}

@Composable
fun ProgressWheelWidget(state: MainUiState) {
    val comp = state.completionPercentage
    val remainingHours = (state.totalEstimatedTime - state.totalTrackedTime).coerceAtLeast(0L) / (1000 * 60 * 60f)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFF6750A4).copy(alpha = 0.2f), RoundedCornerShape(32.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF)),
        shape = RoundedCornerShape(32.dp)
    ) {
        Row(
            modifier = Modifier.padding(24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Sprint Progress",
                    color = Color(0xFF21005D),
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    fontSize = 18.sp
                )
                Text(
                    text = "Interactive workspace completion analysis",
                    color = Color(0xFF21005D).copy(alpha = 0.8f),
                    fontSize = 11.sp,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                Row {
                    Column(modifier = Modifier.padding(end = 16.dp)) {
                        Text("Done Rate", color = Color(0xFF21005D).copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text("${comp.toInt()}%", color = Color(0xFF21005D), fontWeight = FontWeight.Black, fontSize = 22.sp)
                    }
                    Column {
                        Text("Rem. Time", color = Color(0xFF21005D).copy(alpha = 0.7f), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        Text(String.format("%.1fh", remainingHours), color = AccentYCOrange, fontWeight = FontWeight.Black, fontSize = 22.sp)
                    }
                }
            }

            // ARC PROGRESS CANVAS METRIC (Custom Canvas)
            Box(
                modifier = Modifier.size(80.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(80.dp)) {
                    // Gray background track
                    drawCircle(
                        color = Color(0xFFD0BCFE),
                        radius = size.width / 2f,
                        style = Stroke(width = 8.dp.toPx())
                    )

                    // Green foreground completion arc
                    drawArc(
                        color = AccentYCOrange,
                        startAngle = -90f,
                        sweepAngle = (comp / 100f) * 360f,
                        useCenter = false,
                        topLeft = Offset(4.dp.toPx(), 4.dp.toPx()),
                        size = Size(size.width - 8.dp.toPx(), size.height - 8.dp.toPx()),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                Text(
                    text = "${comp.toInt()}%",
                    color = Color(0xFF21005D),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
fun ActiveFocusRibbon(focusState: FocusService.ServiceState, viewModel: ChronoNoteViewModel) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, AccentYCOrange.copy(alpha = 0.3f), RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFEADDFF)),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(AccentYCOrange)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Focus: ${focusState.activeTaskTitle ?: "Work session"}", color = Color(0xFF21005D), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    val min = focusState.secondsRemaining / 60
                    val sec = focusState.secondsRemaining % 60
                    Text(String.format("Ticking Down: %02d:%02d", min, sec), color = AccentYCOrange, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            IconButton(
                onClick = { viewModel.stopPomodoro(context) },
                colors = IconButtonDefaults.iconButtonColors(containerColor = AccentYCOrange)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = "Stop focus button", tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
fun ProjectHierarchyCard(project: Task, allTasks: List<Task>, viewModel: ChronoNoteViewModel) {
    val subtasks = allTasks.filter { it.parentTaskId == project.id }
    val completedSub = subtasks.count { it.isCompleted }
    val progress = if (subtasks.isNotEmpty()) {
        (completedSub.toFloat() / subtasks.size) * 100f
    } else {
        if (project.isCompleted) 100f else 0f
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Project Title Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Checkbox(
                        checked = project.isCompleted,
                        onCheckedChange = { viewModel.updateTaskCompletion(project, it) },
                        colors = CheckboxDefaults.colors(checkedColor = NeonEmerald)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Column {
                        Text(
                            text = project.title,
                            color = DarkText,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            textDecoration = if (project.isCompleted) TextDecoration.LineThrough else null,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (project.description.isNotBlank()) {
                            Text(
                                text = project.description,
                                color = MutedText,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${progress.toInt()}%",
                        color = if (progress == 100f) NeonEmerald else AccentYCOrange,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )

                    IconButton(onClick = { viewModel.softDeleteTask(project) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MutedText, modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (subtasks.isNotEmpty()) {
                Divider(color = CardBorderColor, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    subtasks.forEach { sub ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Checkbox(
                                    checked = sub.isCompleted,
                                    onCheckedChange = { viewModel.updateTaskCompletion(sub, it) },
                                    colors = CheckboxDefaults.colors(checkedColor = NeonEmerald),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sub.title,
                                    color = if (sub.isCompleted) MutedText else DarkText,
                                    fontSize = 12.sp,
                                    textDecoration = if (sub.isCompleted) TextDecoration.LineThrough else null,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Pin to active tracker button
                                IconButton(
                                    onClick = { viewModel.selectFocusTask(sub) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Default.PlayArrow,
                                        contentDescription = "Pin to focus",
                                        tint = if (viewModel.uiState.value.selectedTaskForFocus?.id == sub.id) AccentYCOrange else MutedText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { viewModel.softDeleteTask(sub) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete subtask", tint = MutedText.copy(alpha = 0.5f), modifier = Modifier.size(14.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- TAB 2: WIKI NOTES WITH SEMANTIC SEARCH & HISTORIC VERSION CONTROLS ---
@Composable
fun NotesWikiView(state: MainUiState, viewModel: ChronoNoteViewModel) {
    var showCreateNoteDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // SEMANTIC SEARCH MODULE (Step Elements)
        TextField(
            value = state.searchQuery,
            onValueChange = { viewModel.updateSearchQuery(it) },
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
            placeholder = { Text("Offline Semantic Search...", color = MutedText) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search", tint = MutedText) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = CharcoalGray,
                unfocusedContainerColor = CharcoalGray,
                focusedTextColor = DarkText,
                unfocusedTextColor = DarkText,
                cursorColor = AccentYCOrange,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(14.dp),
            singleLine = true
        )

        Spacer(modifier = Modifier.height(12.dp))

        // SEARCH METADATA INDICATOR (Cosine weights feedback)
        if (state.searchQuery.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Concept Search Matches:", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Text("Offline Weights Enabled", color = NeonEmerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        // DOUBLE-PANE DETAILS
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // LEFT COLUMN - Note List
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("My Notes Ledger", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    IconButton(
                        onClick = { showCreateNoteDialog = true },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Add Note", tint = AccentYCOrange)
                    }
                }

                val notesListToShow = if (state.searchQuery.isNotBlank()) {
                    state.searchResults.map { it.first }
                } else {
                    state.notes
                }

                if (notesListToShow.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSlate)
                            .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp))
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No notes found.", color = MutedText, fontSize = 12.sp)
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(notesListToShow) { note ->
                            val score = state.searchResults.firstOrNull { it.first.id == note.id }?.second
                            val isSelected = state.selectedNote?.id == note.id

                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectNote(note) }
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) AccentYCOrange else CardBorderColor,
                                        shape = RoundedCornerShape(12.dp)
                                    ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) Color(0xFFEADDFF) else SurfaceSlate
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, color = DarkText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            note.content,
                                            color = MutedText,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    if (score != null) {
                                        Surface(
                                            color = AccentYCOrange.copy(alpha = 0.2f),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = String.format("%.2f", score),
                                                color = AccentYCOrange,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 9.sp,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // RIGHT COLUMN - Version Logs Editor Panel
            Column(modifier = Modifier.weight(1.2f)) {
                if (state.selectedNote != null) {
                    NoteViewerAndHistorian(state = state, viewModel = viewModel)
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(14.dp))
                            .background(SurfaceSlate)
                            .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Edit, contentDescription = "Select", tint = MutedText, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Select an offline ledger item to inspect version branches.", color = MutedText, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }

    if (showCreateNoteDialog) {
        CreateNoteDialog(
            onDismiss = { showCreateNoteDialog = false },
            onConfirm = { title, content, isTemp ->
                viewModel.createNote(title, content, isTemp)
                showCreateNoteDialog = false
            }
        )
    }
}@Composable
fun NoteViewerAndHistorian(state: MainUiState, viewModel: ChronoNoteViewModel) {
    val note = state.selectedNote ?: return
    var currentTitle by remember(note.id) { mutableStateOf(note.title) }
    var currentContent by remember(note.id) { mutableStateOf(note.content) }
    var commitMessage by remember { mutableStateOf("") }
    var showCommitDialog by remember { mutableStateOf(false) }

    // Dual Version Compare Tool State
    var isCompareMode by remember(note.id) { mutableStateOf(false) }
    var baseVersion by remember(note.id) { mutableStateOf<NoteVersion?>(null) } // null = Current
    var targetVersion by remember(note.id) { mutableStateOf<NoteVersion?>(null) } // null = Current

    var showBaseDropdown by remember { mutableStateOf(false) }
    var showTargetDropdown by remember { mutableStateOf(false) }

    val baseText = remember(note.content, baseVersion, state.noteVersions) {
        if (baseVersion == null) note.content else {
            val ops = com.example.domain.diff.DiffEngine.deserializeDiff(baseVersion!!.diffString)
            ops.filter { it is DiffOp.Keep || it is DiffOp.Add }.joinToString("") { it.text }
        }
    }

    val targetText = remember(note.content, targetVersion, state.noteVersions) {
        if (targetVersion == null) note.content else {
            val ops = com.example.domain.diff.DiffEngine.deserializeDiff(targetVersion!!.diffString)
            ops.filter { it is DiffOp.Keep || it is DiffOp.Add }.joinToString("") { it.text }
        }
    }

    val customDiffOps = remember(baseText, targetText) {
        com.example.domain.diff.DiffEngine.computeDiff(baseText, targetText)
    }

    Card(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
        colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Note Top Command Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Actions
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = { viewModel.selectNote(null) }) {
                        Icon(Icons.Default.Refresh, contentDescription = "Back", tint = MutedText)
                    }

                    if (state.isEditingNote) {
                        Box {
                            Button(
                                onClick = { showCommitDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Commit", fontWeight = FontWeight.Bold, color = CharcoalGray, fontSize = 11.sp)
                            }
                        }
                    } else {
                        Button(
                            onClick = { viewModel.setEditing(true) },
                            colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Edit File", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(onClick = { viewModel.createTemplateSnapshot(note) }) {
                        Icon(Icons.Default.Star, contentDescription = "Save Template snapshot", tint = AccentYCOrange)
                    }
                    IconButton(onClick = { viewModel.softDeleteNote(note) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Soft deletes note", tint = MutedText)
                    }
                }
            }

            Divider(color = CardBorderColor, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))

            if (state.isEditingNote) {
                var editorMode by remember { mutableStateOf("split") } // "edit", "preview", "split"

                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Markdown Editing Workspace", style = MaterialTheme.typography.labelMedium.copy(color = AccentYCOrange, fontWeight = FontWeight.Bold))
                    
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        arrayOf("edit" to "Editor", "preview" to "Preview", "split" to "Split").forEach { (mode, label) ->
                            val isSel = editorMode == mode
                            Button(
                                onClick = { editorMode = mode },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) AccentYCOrange else CharcoalGray,
                                    contentColor = if (isSel) Color.White else DarkText
                                ),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier.height(24.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Divider(color = CardBorderColor.copy(alpha = 0.5f), thickness = 0.5.dp, modifier = Modifier.padding(bottom = 8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (editorMode == "edit" || editorMode == "split") {
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = currentTitle,
                                onValueChange = { currentTitle = it },
                                placeholder = { Text("Title") },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = DarkText, fontWeight = FontWeight.Bold),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = DarkText,
                                    unfocusedTextColor = DarkText,
                                    focusedBorderColor = AccentYCOrange,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            OutlinedTextField(
                                value = currentContent,
                                onValueChange = { currentContent = it },
                                placeholder = { Text("Note markdown content here...") },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = DarkText),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = DarkText,
                                    unfocusedTextColor = DarkText,
                                    focusedBorderColor = AccentYCOrange,
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                modifier = Modifier.fillMaxWidth().weight(1f)
                            )
                        }
                    }

                    if (editorMode == "preview" || editorMode == "split") {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(CharcoalGray, RoundedCornerShape(8.dp))
                                .border(1.dp, CardBorderColor, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                "Live rendered view",
                                color = AccentYCOrange,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            Divider(color = CardBorderColor.copy(alpha = 0.5f), thickness = 0.5.dp, modifier = Modifier.padding(bottom = 6.dp))

                            MarkdownPreview(text = currentContent, tasks = state.tasks, viewModel = viewModel, modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // VIEWER AND HISTORY LOGS SPLIT VIEW
                if (isCompareMode) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Dual Revision Diff Analyzer", color = AccentYCOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                        Spacer(modifier = Modifier.height(6.dp))
                        
                        // Selectors Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Base dropdown
                            Box(modifier = Modifier.weight(1f)) {
                                Button(
                                    onClick = { showBaseDropdown = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = CharcoalGray),
                                    modifier = Modifier.fillMaxWidth().height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "Base: " + (baseVersion?.commitHash ?: "Current"), 
                                        color = DarkText, 
                                        fontSize = 10.sp, 
                                        fontWeight = FontWeight.Bold,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1
                                    )
                                }
                                DropdownMenu(expanded = showBaseDropdown, onDismissRequest = { showBaseDropdown = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Current Note Version", fontSize = 11.sp) },
                                        onClick = {
                                            baseVersion = null
                                            showBaseDropdown = false
                                        }
                                    )
                                    state.noteVersions.forEach { version ->
                                        DropdownMenuItem(
                                            text = { Text("[${version.commitHash}] - ${version.commitMessage}", fontSize = 11.sp) },
                                            onClick = {
                                                baseVersion = version
                                                showBaseDropdown = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Target dropdown
                            Box(modifier = Modifier.weight(1f)) {
                                Button(
                                    onClick = { showTargetDropdown = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = CharcoalGray),
                                    modifier = Modifier.fillMaxWidth().height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = "Compare: " + (targetVersion?.commitHash ?: "Current"), 
                                        color = DarkText, 
                                        fontSize = 10.sp, 
                                        fontWeight = FontWeight.Bold,
                                        overflow = TextOverflow.Ellipsis,
                                        maxLines = 1
                                    )
                                }
                                DropdownMenu(expanded = showTargetDropdown, onDismissRequest = { showTargetDropdown = false }) {
                                    DropdownMenuItem(
                                        text = { Text("Current Note Version", fontSize = 11.sp) },
                                        onClick = {
                                            targetVersion = null
                                            showTargetDropdown = false
                                        }
                                    )
                                    state.noteVersions.forEach { version ->
                                        DropdownMenuItem(
                                            text = { Text("[${version.commitHash}] - ${version.commitMessage}", fontSize = 11.sp) },
                                            onClick = {
                                                targetVersion = version
                                                showTargetDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Diff Display Box
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CharcoalGray)
                                .border(1.dp, CardBorderColor, RoundedCornerShape(8.dp))
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    customDiffOps.forEach { op ->
                                        when (op) {
                                            is DiffOp.Keep -> {
                                                withStyle(style = SpanStyle(color = DarkText)) {
                                                    append(op.text)
                                                }
                                            }
                                            is DiffOp.Add -> {
                                                withStyle(style = SpanStyle(color = NeonEmerald, background = Color(0xFFE8F5E9))) {
                                                    append(op.text)
                                                }
                                            }
                                            is DiffOp.Delete -> {
                                                withStyle(style = SpanStyle(color = Color(0xFFC62828), textDecoration = TextDecoration.LineThrough, background = Color(0xFFFFEBEE))) {
                                                    append(op.text)
                                                }
                                            }
                                        }
                                    }
                                },
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                lineHeight = 16.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Rollback options
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (baseVersion == null) {
                                        viewModel.setFeedback("Base version is already the current note state.")
                                    } else {
                                        viewModel.rollbackToVersion(note.id, baseVersion!!)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange)
                            ) {
                                Text(
                                    text = "Restore Base [${baseVersion?.commitHash ?: "Current"}]", 
                                    fontWeight = FontWeight.Bold, 
                                    fontSize = 10.sp, 
                                    color = Color.White
                                )
                            }

                            Button(
                                onClick = {
                                    if (targetVersion == null) {
                                        viewModel.setFeedback("Compare version is already the current note state.")
                                    } else {
                                        viewModel.rollbackToVersion(note.id, targetVersion!!)
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                            ) {
                                Text(
                                    text = "Restore Target [${targetVersion?.commitHash ?: "Current"}]", 
                                    fontWeight = FontWeight.Bold, 
                                    fontSize = 10.sp, 
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    if (state.selectedVersion == null) {
                        // Regular Note Content Rendering with rich styled rendering representation!
                        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                            Text(note.title, color = DarkText, fontWeight = FontWeight.Bold, fontSize = 16.sp, fontFamily = FontFamily.Serif)
                            Spacer(modifier = Modifier.height(10.dp))
                            MarkdownPreview(text = note.content, tasks = state.tasks, viewModel = viewModel)
                        }
                    } else {
                        // GIT RED/GREEN DIFFERENTIAL VIEWER
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Diff Comparison Log [${state.selectedVersion.commitHash}]", color = AccentYCOrange, fontWeight = FontWeight.Bold, fontSize = 11.sp, fontFamily = FontFamily.Monospace)
                            Text(state.selectedVersion.commitMessage, color = DarkText, fontWeight = FontWeight.Bold, fontSize = 13.sp)

                            Spacer(modifier = Modifier.height(8.dp))

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(CharcoalGray)
                                    .border(1.dp, CardBorderColor, RoundedCornerShape(8.dp))
                                    .padding(10.dp)
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(
                                    text = buildAnnotatedString {
                                        state.selectedVersionDiff.forEach { op ->
                                            when (op) {
                                                is DiffOp.Keep -> {
                                                    withStyle(style = SpanStyle(color = DarkText)) {
                                                        append(op.text)
                                                    }
                                                }
                                                is DiffOp.Add -> {
                                                    withStyle(style = SpanStyle(color = NeonEmerald, background = Color(0xFFE8F5E9))) {
                                                        append(op.text)
                                                    }
                                                }
                                                is DiffOp.Delete -> {
                                                    withStyle(style = SpanStyle(color = Color(0xFFC62828), textDecoration = TextDecoration.LineThrough, background = Color(0xFFFFEBEE))) {
                                                        append(op.text)
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 16.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = { viewModel.rollbackToVersion(note.id, state.selectedVersion) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange)
                            ) {
                                Text("Rollback File to Selected Version", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.White)
                            }
                        }
                    }
                }

                // BOTTOM VERSION LEDGER SELECTOR
                Divider(color = CardBorderColor, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Git Commit Ledger", color = MutedText, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    
                    Button(
                        onClick = { isCompareMode = !isCompareMode },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCompareMode) AccentYCOrange else CharcoalGray,
                            contentColor = if (isCompareMode) Color.White else DarkText
                        ),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.height(24.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.List, contentDescription = null, modifier = Modifier.size(11.dp), tint = if (isCompareMode) Color.White else DarkText)
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(if (isCompareMode) "Exit Compare Mode" else "Compare Revisions", fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Button(
                            onClick = { 
                                viewModel.selectVersion(null) 
                                isCompareMode = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (state.selectedVersion == null && !isCompareMode) AccentYCOrange else CharcoalGray,
                                contentColor = if (state.selectedVersion == null && !isCompareMode) Color.White else Color(0xFF21005D)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Text("Current", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    items(state.noteVersions) { version ->
                        val isSelected = state.selectedVersion?.id == version.id && !isCompareMode
                        Button(
                            onClick = { 
                                viewModel.selectVersion(version) 
                                isCompareMode = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSelected) AccentYCOrange else CharcoalGray,
                                contentColor = if (isSelected) Color.White else Color(0xFF21005D)
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp)
                        ) {
                            Text("[${version.commitHash}]", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (showCommitDialog) {
        AlertDialog(
            onDismissRequest = { showCommitDialog = false },
            title = { Text("Record Differential Commit", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = commitMessage,
                    onValueChange = { commitMessage = it },
                    placeholder = { Text("e.g., Updated documentation layout") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateNote(note.id, currentTitle, currentContent, commitMessage.ifBlank { "Git patch saving" })
                        viewModel.setEditing(false)
                        showCommitDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                ) {
                    Text("Commit Changes", color = CharcoalGray)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCommitDialog = false }) {
                    Text("Cancel", color = MutedText)
                }
            }
        )
    }
}

// Helpers for Markdown Rendering
@Composable
fun MarkdownPreview(text: String, tasks: List<Task>, viewModel: ChronoNoteViewModel, modifier: Modifier = Modifier) {
    val lines = text.split("\n")
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        var isInsideCodeBlock = false
        val codeBlockLines = mutableListOf<String>()

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.startsWith("```")) {
                if (isInsideCodeBlock) {
                    CodeBlock(codeBlockLines.joinToString("\n"))
                    codeBlockLines.clear()
                    isInsideCodeBlock = false
                } else {
                    isInsideCodeBlock = true
                }
                continue
            }

            if (isInsideCodeBlock) {
                codeBlockLines.add(line)
                continue
            }

            when {
                line.startsWith("# ") -> {
                    Text(
                        text = parseInlineMarkdown(line.substring(2)),
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                        fontFamily = FontFamily.Serif
                    )
                }
                line.startsWith("## ") -> {
                    Text(
                        text = parseInlineMarkdown(line.substring(3)),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                        fontFamily = FontFamily.Serif
                    )
                }
                line.startsWith("### ") -> {
                    Text(
                        text = parseInlineMarkdown(line.substring(4)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkText,
                        modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                        fontFamily = FontFamily.Serif
                    )
                }
                line.trim().startsWith("- ") || line.trim().startsWith("* ") -> {
                    val rawContent = line.trim().substring(2)
                    Row(
                        modifier = Modifier.padding(start = 6.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Text("• ", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = AccentYCOrange)
                        Column(modifier = Modifier.weight(1f)) {
                            RenderLineWithInlineTasks(rawContent, tasks, viewModel)
                        }
                    }
                }
                line.isBlank() -> {
                    Spacer(modifier = Modifier.height(2.dp))
                }
                else -> {
                    RenderLineWithInlineTasks(line, tasks, viewModel)
                }
            }
        }

        if (isInsideCodeBlock && codeBlockLines.isNotEmpty()) {
            CodeBlock(codeBlockLines.joinToString("\n"))
        }
    }
}

@Composable
fun CodeBlock(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF2C2C2C)),
        shape = RoundedCornerShape(6.dp)
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text(
                text = text,
                color = Color(0xFFE0E0E0),
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun RenderLineWithInlineTasks(line: String, tasks: List<Task>, viewModel: ChronoNoteViewModel) {
    val regex = Regex("#task-(\\d+)")
    val matches = regex.findAll(line).toList()

    if (matches.isEmpty()) {
        Text(text = parseInlineMarkdown(line), color = DarkText, fontSize = 12.sp, lineHeight = 18.sp)
        return
    }

    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        var formattedLine = line
        matches.forEach { match ->
            val taskIdStr = match.groupValues[1]
            val task = tasks.find { it.id == taskIdStr.toLongOrNull() ?: -1L }
            formattedLine = formattedLine.replace(match.value, " [Task: ${task?.title ?: "#$taskIdStr"}] ")
        }
        
        Text(text = parseInlineMarkdown(formattedLine), color = DarkText, fontSize = 12.sp, lineHeight = 18.sp)
        
        Row(
            modifier = Modifier.padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            matches.forEach { match ->
                val taskIdStr = match.groupValues[1]
                val taskVal = tasks.find { it.id == taskIdStr.toLongOrNull() ?: -1L }
                if (taskVal != null) {
                    Button(
                        onClick = { viewModel.updateTaskCompletion(taskVal, !taskVal.isCompleted) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (taskVal.isCompleted) Color(0xFFC8E6C9) else Color(0xFFFFCC80),
                            contentColor = if (taskVal.isCompleted) Color(0xFF1B5E20) else Color(0xFFE65100)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(24.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (taskVal.isCompleted) Icons.Default.CheckCircle else Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = taskVal.title,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textDecoration = if (taskVal.isCompleted) TextDecoration.LineThrough else null,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

fun parseInlineMarkdown(text: String): androidx.compose.ui.text.AnnotatedString {
    return androidx.compose.ui.text.buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            if (i < text.length - 1 && text[i] == '*' && text[i + 1] == '*') {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(i + 2, end))
                    }
                    i = end + 2
                    continue
                }
            } else if (text[i] == '*') {
                val end = text.indexOf("*", i + 1)
                if (end != -1 && (end == i + 1 || text[end - 1] != '*')) {
                    withStyle(SpanStyle(fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                    continue
                }
            } else if (text[i] == '`') {
                val end = text.indexOf("`", i + 1)
                if (end != -1) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = Color(0xFFD81B60), background = Color(0xFFECEFF1).copy(alpha = 0.5f))) {
                        append(text.substring(i + 1, end))
                    }
                    i = end + 1
                    continue
                }
            }
            append(text[i].toString())
            i++
        }
    }
}

fun isSameDay(time1: Long, time2: Long): Boolean {
    val cal1 = Calendar.getInstance().apply { timeInMillis = time1 }
    val cal2 = Calendar.getInstance().apply { timeInMillis = time2 }
    return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
           cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}

data class HeatmapDay(
    val dateMillis: Long,
    val dayOfWeek: String,
    val notesCreatedCount: Int,
    val focusSecondsTracked: Long,
    val formattedDate: String
)

// --- TAB 3: FOCUS ZONE & AMBIENT AUDIO SYNTHESIS FOREGROUND ENGINE ---
@Composable
fun FocusZoneView(state: MainUiState, focusState: FocusService.ServiceState, viewModel: ChronoNoteViewModel) {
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
                .border(1.dp, Color(0xFF6750A4).copy(alpha = 0.2f), RoundedCornerShape(24.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF21005D)),
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("ALPHA FOCUS ENGINE", color = Color(0xFFD0BCFE), fontWeight = FontWeight.Bold, fontSize = 12.sp, letterSpacing = 2.sp, fontFamily = FontFamily.Monospace)
                Spacer(modifier = Modifier.height(16.dp))

                // TIMER VISUAL RING (Ticking Progress overlay)
                val durationRem = focusState.secondsRemaining
                val totalSec = focusState.totalSessionSeconds
                val progressFraction = if (totalSec > 0) durationRem.toFloat() / totalSec else 1f
                val minStr = String.format("%02d", durationRem / 60)
                val secStr = String.format("%02d", durationRem % 60)

                Box(
                    modifier = Modifier.size(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(color = Color(0xFF6750A4), radius = size.width / 2.1f, style = Stroke(width = 12.dp.toPx()))
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = progressFraction * 360f,
                            useCenter = false,
                            topLeft = Offset(8.dp.toPx(), 8.dp.toPx()),
                            size = Size(size.width - 16.dp.toPx(), size.height - 16.dp.toPx()),
                            style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$minStr:$secStr", color = Color.White, fontWeight = FontWeight.Black, fontSize = 38.sp, fontFamily = FontFamily.Serif)
                        Text(if (focusState.isRunning) "ACTIVE FOCUS" else "IDLE SESSION", color = Color(0xFFD0BCFE), fontSize = 10.sp, fontWeight = FontWeight.Bold, fontFamily = FontFamily.Monospace)
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Target Task Selector Dropdown
                Text("Select Task Pipeline:", color = Color(0xFFD0BCFE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    items(state.tasks.filter { !it.isCompleted }) { task ->
                        val isSelected = state.selectedTaskForFocus?.id == task.id
                        Card(
                            modifier = Modifier
                                .clickable { viewModel.selectFocusTask(task) }
                                .border(1.dp, if (isSelected) Color(0xFFD0BCFE) else Color(0xFF6750A4), RoundedCornerShape(10.dp)),
                            colors = CardDefaults.cardColors(containerColor = if (isSelected) Color(0xFF6750A4) else Color(0xFF381E72)),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(task.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }
            }
        }

        // AMBIENT ANALOG SYNTH PANEL (AudioTrack generation beats vs white noise)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardBorderColor, RoundedCornerShape(18.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            shape = RoundedCornerShape(18.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("AMBIENT FOCUS NOISE GENERATOR", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Local hardware binaural waves synthesize on-the-fly.", color = MutedText, fontSize = 10.sp)

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    arrayOf("SILENT", "WHITE_NOISE", "BINAURAL").forEach { type ->
                        val isSel = focusState.audioType == type
                        Button(
                            onClick = { viewModel.changeFocusAudio(context, type) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isSel) NeonEmerald else CharcoalGray
                            ),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = when (type) {
                                    "SILENT" -> "Mute"
                                    "WHITE_NOISE" -> "Static"
                                    "BINAURAL" -> "Alpha Binaural"
                                    else -> type
                                },
                                color = if (isSel) Color.White else Color(0xFF21005D),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // MAIN CONTROL TRIGGER KEYS
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextField(
                value = focusDurationMin,
                onValueChange = { focusDurationMin = it },
                label = { Text("Minutes", color = MutedText, fontSize = 10.sp) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = CharcoalGray,
                    unfocusedContainerColor = CharcoalGray,
                    focusedTextColor = DarkText,
                    unfocusedTextColor = DarkText,
                    focusedIndicatorColor = AccentYCOrange,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.width(90.dp),
                shape = RoundedCornerShape(12.dp)
            )

            if (focusState.isRunning) {
                Button(
                    onClick = { viewModel.pausePomodoro(context) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Pause Interval", fontWeight = FontWeight.Bold, color = Color.White)
                }

                Button(
                    onClick = { viewModel.stopPomodoro(context) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Log Focus", fontWeight = FontWeight.Bold, color = Color.White)
                }
            } else {
                Button(
                    onClick = {
                        val duration = focusDurationMin.toIntOrNull() ?: 25
                        viewModel.startPomodoro(
                            context,
                            state.selectedTaskForFocus?.id,
                            state.selectedTaskForFocus?.title ?: "Ambient Deep Work",
                            duration
                        )
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Assemble Deep Flow", fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
    }
}

// --- TAB 4: TIME-AUDIT HEAT MAP CUSTOM INTERACTIVE GRID ---
@Composable
fun MetricsView(state: MainUiState, viewModel: ChronoNoteViewModel) {
    var rawBackupText by remember { mutableStateOf("") }
    var showImportBackupDialog by remember { mutableStateOf(false) }
    var selectedHeatmapDay by remember { mutableStateOf<HeatmapDay?>(null) }

    val calendar = Calendar.getInstance()
    // Find the Monday of 13 weeks ago to make a nice 14-column layout (14 columns * 7 days = 98 cells)
    calendar.add(Calendar.WEEK_OF_YEAR, -13)
    calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
    calendar.set(Calendar.HOUR_OF_DAY, 0)
    calendar.set(Calendar.MINUTE, 0)
    calendar.set(Calendar.SECOND, 0)
    calendar.set(Calendar.MILLISECOND, 0)

    val heatmapDays = remember(state.notes, state.timeLogs) {
        List(98) { i ->
            val cellCal = Calendar.getInstance().apply {
                timeInMillis = calendar.timeInMillis
                add(Calendar.DAY_OF_YEAR, i)
            }
            val dateMillis = cellCal.timeInMillis
            
            // Calculate metrics for this day
            val notesCount = state.notes.count { isSameDay(it.createdAt, dateMillis) }
            // Sum tracked time from logs on this day
            val focusSecs = state.timeLogs.filter { isSameDay(it.startTimeMillis, dateMillis) }
                .sumOf { it.durationMillis / 1000L }
            
            val fmt = SimpleDateFormat("MMMM dd, yyyy", Locale.US)
            val formattedDate = fmt.format(cellCal.time)
            
            val dowFmt = SimpleDateFormat("EEE", Locale.US)
            val dayOfWeekName = dowFmt.format(cellCal.time)

            HeatmapDay(
                dateMillis = dateMillis,
                dayOfWeek = dayOfWeekName,
                notesCreatedCount = notesCount,
                focusSecondsTracked = focusSecs,
                formattedDate = formattedDate
            )
        }
    }

    val weeks = remember(heatmapDays) { heatmapDays.chunked(7) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // TIME AUDIT MAP HEADING
        Text("Sprint Time-Audit Heat Map", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 16.sp)

        // METRICS CANVAS GRAPH (Custom drew Activity Heat Map grid - 7 rows, 14 columns of grid)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Productivity & Focus Footprint", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Grids shade focus intensity and notes creation across recently tracked sessions.", color = MutedText, fontSize = 11.sp, modifier = Modifier.padding(bottom = 16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(end = 6.dp, top = 2.dp)
                    ) {
                        val dayLabels = listOf("Mon", "", "Wed", "", "Fri", "", "Sun")
                        dayLabels.forEach { label ->
                            Text(
                                text = label, 
                                color = MutedText, 
                                fontSize = 9.sp, 
                                modifier = Modifier.height(18.dp),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    weeks.forEach { week ->
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEach { day ->
                                val focusHours = day.focusSecondsTracked / 3600f
                                val activityValue = focusHours + (day.notesCreatedCount * 0.5f)
                                
                                val tintColor = when {
                                    activityValue == 0f -> CharcoalGray
                                    activityValue < 1f -> AccentYCOrange.copy(alpha = 0.25f)
                                    activityValue < 3f -> AccentYCOrange.copy(alpha = 0.55f)
                                    activityValue < 6f -> AccentYCOrange.copy(alpha = 0.8f)
                                    else -> AccentYCOrange
                                }

                                val isSelected = selectedHeatmapDay?.dateMillis == day.dateMillis

                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(tintColor)
                                        .border(
                                            width = if (isSelected) 2.dp else 0.5.dp,
                                            color = if (isSelected) Color.Black else CardBorderColor.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .clickable { selectedHeatmapDay = day }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Less", color = MutedText, fontSize = 9.sp)
                        Spacer(modifier = Modifier.width(4.dp))
                        arrayOf(0f, 0.5f, 2f, 5f, 8f).forEach { activity ->
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(
                                        when {
                                            activity == 0f -> CharcoalGray
                                            activity < 1f -> AccentYCOrange.copy(alpha = 0.25f)
                                            activity < 3f -> AccentYCOrange.copy(alpha = 0.55f)
                                            activity < 6f -> AccentYCOrange.copy(alpha = 0.8f)
                                            else -> AccentYCOrange
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                        }
                        Text("More Activity", color = MutedText, fontSize = 9.sp)
                    }
                }

                // Selected Day Details or Friendly Instruction
                selectedHeatmapDay?.let { day ->
                    Spacer(modifier = Modifier.height(12.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = AccentYCOrange.copy(alpha = 0.1f)),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AccentYCOrange.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(day.formattedDate, fontWeight = FontWeight.Bold, color = AccentYCOrange, fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Column {
                                    Text("Focus Time Tracked", color = MutedText, fontSize = 10.sp)
                                    val hrs = day.focusSecondsTracked / 3600f
                                    val mins = (day.focusSecondsTracked % 3600) / 60
                                    Text(
                                        text = if (day.focusSecondsTracked == 0L) "0m" else "${hrs.toInt()}h ${mins}m", 
                                        fontWeight = FontWeight.Bold, 
                                        color = DarkText, 
                                        fontSize = 14.sp
                                    )
                                }
                                Column {
                                    Text("Offline Notes Created", color = MutedText, fontSize = 10.sp)
                                    Text("${day.notesCreatedCount} notes", fontWeight = FontWeight.Bold, color = DarkText, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                } ?: run {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "💡 Tap or hover over any grid cell to view daily tracked focus hours and offline notes ledger stats.",
                        style = MaterialTheme.typography.bodySmall.copy(color = MutedText, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic),
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
            }
        }

        // DATABASE SAVE / EXPORT INTEGRITY BLOCK
        Text("Import / Export Encrypted Backups", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 16.sp)

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
            colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ChronoNote JSON Snapshot Pipeline", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text("Snapshot your local Room database contents into an offline copiable binary schema payload for cold migrations.", color = MutedText, fontSize = 10.sp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = {
                            rawBackupText = viewModel.generateOfflineBackupString()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = AccentYCOrange)
                    ) {
                        Text("Export Snapshot", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }

                    Button(
                        onClick = { showImportBackupDialog = true },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = CharcoalGray),
                        border = BorderStroke(1.dp, CardBorderColor)
                    ) {
                        Text("Import Backup", color = AccentYCOrange, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (rawBackupText.isNotBlank()) {
                    Divider(color = CardBorderColor, thickness = 0.5.dp, modifier = Modifier.padding(vertical = 4.dp))
                    Text("Copiable Backup String:", color = DarkText, fontSize = 11.sp, fontWeight = FontWeight.Bold)

                    OutlinedTextField(
                        value = rawBackupText,
                        onValueChange = { rawBackupText = it },
                        readOnly = true,
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = NeonEmerald, fontFamily = FontFamily.Monospace),
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = CardBorderColor,
                            focusedTextColor = NeonEmerald,
                            unfocusedTextColor = NeonEmerald
                        )
                    )
                }
            }
        }
    }

    if (showImportBackupDialog) {
        var importInputText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportBackupDialog = false },
            title = { Text("Paste ChronoNote Backup", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = importInputText,
                    onValueChange = { importInputText = it },
                    placeholder = { Text("Paste JSON string payload...") },
                    modifier = Modifier.fillMaxWidth().height(180.dp),
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.importOfflineBackupString(importInputText)
                        showImportBackupDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
                ) {
                    Text("Restore Database", color = CharcoalGray)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportBackupDialog = false }) {
                    Text("Cancel", color = MutedText)
                }
            }
        )
    }
}

// --- TAB 5: TRASH REPOSITORY & LIFECYCLE MANAGEMENT ---
@Composable
fun TrashRepoView(state: MainUiState, viewModel: ChronoNoteViewModel) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Trash Repository", color = DarkText, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("30-day sandbox self-purging queue", color = MutedText, fontSize = 11.sp)
            }

            Button(
                onClick = { viewModel.purgeTrashOlderThan30Days() },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Red.copy(alpha = 0.15f)),
                border = BorderStroke(1.dp, Color.Red)
            ) {
                Text("Purge queue items", color = Color.Red, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }

        if (state.trashNotes.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(SurfaceSlate)
                    .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("No items inside trash bin.", color = MutedText, fontSize = 12.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.trashNotes) { note ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, CardBorderColor, RoundedCornerShape(12.dp)),
                        colors = CardDefaults.cardColors(containerColor = SurfaceSlate),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(note.title, color = DarkText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Soft Deleted Note snapshot record", color = MutedText, fontSize = 11.sp)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                IconButton(onClick = { viewModel.restoreNote(note) }) {
                                    Icon(Icons.Default.Refresh, contentDescription = "Restore item", tint = NeonEmerald)
                                }

                                IconButton(onClick = { viewModel.forceDeleteNote(note) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Hard purge item", tint = Color.Red)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- POPUP ACTION DIALOGS ---
@OptIn(ExperimentalMaterial3Api::class)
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
        title = { Text("Assemble New Checkout Node", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("e.g., Code API endpoints") },
                    label = { Text("Task Heading") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    placeholder = { Text("Deep instructions...") },
                    label = { Text("Task Summary") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = estimatedMinutes,
                    onValueChange = { estimatedMinutes = it },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    label = { Text("Scheduled focus minutes") },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isProject = !isProject }
                ) {
                    Checkbox(checked = isProject, onCheckedChange = { isProject = it })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Is Structural Project root?")
                }

                if (!isProject) {
                    Text("Bind to parent milestone project:", color = MutedText, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(activeTasks.filter { it.isProject }) { proj ->
                            val isSel = parentTaskId == proj.id
                            Card(
                                modifier = Modifier
                                    .clickable { parentTaskId = if (isSel) null else proj.id }
                                    .border(1.dp, if (isSel) AccentYCOrange else CardBorderColor, RoundedCornerShape(8.dp)),
                                colors = CardDefaults.cardColors(containerColor = if (isSel) AccentYCOrange.copy(alpha = 0.1f) else CharcoalGray),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(proj.title, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, desc, parentTaskId, isProject, estimatedMinutes.toLongOrNull() ?: 60L)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
            ) {
                Text("Apply Node", color = CharcoalGray)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedText)
            }
        }
    )
}

@Composable
fun CreateNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, content: String, isTemplate: Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var isTemplate by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commit New Knowledge Asset", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("e.g., Pitch Deck Milestones") },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("Write Markdown instructions or references...") },
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().clickable { isTemplate = !isTemplate }
                ) {
                    Checkbox(checked = isTemplate, onCheckedChange = { isTemplate = it })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("As Snapshot Template blueprint?")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(title, content, isTemplate)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = NeonEmerald)
            ) {
                Text("Compile Asset", color = CharcoalGray)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = MutedText)
            }
        }
    )
}
