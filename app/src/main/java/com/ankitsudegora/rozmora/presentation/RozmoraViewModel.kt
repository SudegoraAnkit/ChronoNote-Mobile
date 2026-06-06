package com.ankitsudegora.rozmora.presentation

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankitsudegora.rozmora.compliance.ConsentManager
import com.ankitsudegora.rozmora.data.db.AppDatabase
import com.ankitsudegora.rozmora.data.db.entities.*
import com.ankitsudegora.feature.voiceparser.LocalTaskParser
import com.ankitsudegora.feature.rozmoragrid.GridDay
import com.ankitsudegora.rozmora.service.FocusService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

enum class AdaptiveState { Morning, Work, Evening }

data class RozmoraUiState(
    val tasks: List<Task> = emptyList(),
    val habits: List<Habit> = emptyList(),
    val habitLogs: List<HabitLog> = emptyList(),
    val timeLogs: List<TimeLog> = emptyList(),
    val selectedTaskForFocus: Task? = null,
    val isConsentGranted: Boolean = false,
    val feedbackMessage: String? = null,
    val currentTab: String = "Home", // "Home", "Notes" (Diary), "Focus", "Tracker", "Trash" (Legacy/Settings)
    val gridDays: List<GridDay> = emptyList()
)

class RozmoraViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val taskDao = db.taskDao()
    private val timeLogDao = db.timeLogDao()
    private val habitDao = db.habitDao()
    private val habitLogDao = db.habitLogDao()
    private val consentManager = ConsentManager(application)

    private val _uiState = MutableStateFlow(RozmoraUiState(isConsentGranted = consentManager.isConsentGranted()))
    val uiState: StateFlow<RozmoraUiState> = _uiState.asStateFlow()

    val focusServiceState = FocusService.state

    init {
        if (_uiState.value.isConsentGranted) {
            observeDatabase()
            ensureDefaultTaskExists()
        }
    }

    fun grantConsent() {
        consentManager.setConsentGranted(true)
        _uiState.value = _uiState.value.copy(isConsentGranted = true)
        observeDatabase()
        ensureDefaultTaskExists()
    }

    private fun observeDatabase() {
        viewModelScope.launch {
            val tasksFlow = taskDao.getActiveTasks()
            val habitsFlow = habitDao.getAllHabits()
            val logsFlow = timeLogDao.getAllTimeLogs()
            val habitLogsFlow = habitLogDao.getAllHabitLogs()

            combine(tasksFlow, habitsFlow, logsFlow, habitLogsFlow) { tasks, habits, logs, hLogs ->
                val gridDaysList = computeGridDays(tasks, habits, hLogs, logs)
                _uiState.value.copy(
                    tasks = tasks,
                    habits = habits,
                    timeLogs = logs,
                    habitLogs = hLogs,
                    gridDays = gridDaysList
                )
            }.collect { updated ->
                _uiState.value = updated
            }
        }
    }

    private fun ensureDefaultTaskExists() {
        viewModelScope.launch(Dispatchers.IO) {
            val tasks = taskDao.getActiveTasks().firstOrNull()
            if (tasks.isNullOrEmpty()) {
                taskDao.insertTask(
                    Task(
                        title = "General Study & Work",
                        description = "Default task for tracking focus hours",
                        isCompleted = false,
                        isProject = false
                    )
                )
            }
        }
    }

    fun setFeedback(msg: String?) {
        _uiState.value = _uiState.value.copy(feedbackMessage = msg)
    }

    fun selectTab(tab: String) {
        _uiState.value = _uiState.value.copy(currentTab = tab)
    }

    // --- TASK OPERATIONS ---
    fun createTask(title: String, description: String = "", parentTaskId: Long? = null, isProject: Boolean = false, estimatedMinutes: Long = 60) {
        viewModelScope.launch(Dispatchers.IO) {
            val task = Task(
                title = title,
                description = description,
                parentTaskId = parentTaskId,
                isProject = isProject,
                estimatedTimeMillis = estimatedMinutes * 60 * 1000L
            )
            taskDao.insertTask(task)
            withContext(Dispatchers.Main) {
                setFeedback("Task '$title' saved!")
            }
        }
    }

    fun updateTaskCompletion(task: Task, isCompleted: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            taskDao.updateTask(task.copy(isCompleted = isCompleted))
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch(Dispatchers.IO) {
            taskDao.deleteTask(task)
        }
    }

    // --- HABIT OPERATIONS ---
    fun createHabit(title: String, description: String = "", isGoodHabit: Boolean = true, targetDaysPerWeek: Int = 7) {
        viewModelScope.launch(Dispatchers.IO) {
            val habit = Habit(
                title = title,
                description = description,
                isGoodHabit = isGoodHabit,
                targetDaysPerWeek = targetDaysPerWeek
            )
            habitDao.insertHabit(habit)
            withContext(Dispatchers.Main) {
                setFeedback("Habit '$title' created!")
            }
        }
    }

    fun logHabitAction(habitId: Long, isGoodHabit: Boolean, isCompleted: Boolean, isResisted: Boolean = false, isLapsed: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val normalizedToday = getNormalizedDayMillis(System.currentTimeMillis())
            // Retrieve existing log for today if any, else insert
            val logs = habitLogDao.getLogsForHabit(habitId).firstOrNull() ?: emptyList()
            val existing = logs.find { getNormalizedDayMillis(it.dateTimestampMillis) == normalizedToday }
            if (existing != null) {
                habitLogDao.updateHabitLog(
                    existing.copy(
                        isCompleted = isCompleted,
                        isResisted = isResisted,
                        isLapsed = isLapsed
                    )
                )
            } else {
                habitLogDao.insertHabitLog(
                    HabitLog(
                        habitId = habitId,
                        dateTimestampMillis = System.currentTimeMillis(),
                        isCompleted = isCompleted,
                        isResisted = isResisted,
                        isLapsed = isLapsed
                    )
                )
            }
        }
    }

    fun deleteHabit(habit: Habit) {
        viewModelScope.launch(Dispatchers.IO) {
            habitDao.deleteHabit(habit)
        }
    }

    // --- POMODORO TIMER CONTROL ---
    fun selectFocusTask(task: Task?) {
        _uiState.value = _uiState.value.copy(selectedTaskForFocus = task)
    }

    fun startPomodoro(context: Context, taskId: Long?, taskTitle: String?, durationMinutes: Int = 25) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_START
            putExtra(FocusService.EXTRA_TASK_ID, taskId ?: -1L)
            putExtra(FocusService.EXTRA_TASK_TITLE, taskTitle)
            putExtra(FocusService.EXTRA_TOTAL_SECONDS, durationMinutes * 60)
        }
        context.startForegroundService(intent)
        setFeedback("Focus session started.")
    }

    fun pausePomodoro(context: Context) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_PAUSE
        }
        context.startService(intent)
        setFeedback("Focus session paused.")
    }

    fun stopPomodoro(context: Context) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_STOP
        }
        context.startService(intent)
        setFeedback("Focus session saved locally.")
    }

    fun changeFocusAudio(context: Context, audioType: String) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_SET_AUDIO
            putExtra(FocusService.EXTRA_AUDIO_TYPE, audioType)
        }
        context.startService(intent)
    }

    // --- LOCAL NLP VOICE INPUT HOOK ---
    fun parseAndProcessVoiceInput(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch(Dispatchers.Default) {
            val result = LocalTaskParser.parse(text)
            if (result.isHabit) {
                createHabit(
                    title = result.title,
                    description = "Created by Voice Input",
                    isGoodHabit = result.isGoodHabit
                )
            } else {
                createTask(
                    title = result.title,
                    description = "Created by Voice Input",
                    isProject = false,
                    estimatedMinutes = result.extractedHour?.let { 60L } ?: 25L
                )
            }
        }
    }

    // --- COMPLIANCE: PURGE DATA (Right to Be Forgotten) ---
    fun purgeAllUserData(context: Context) {
        viewModelScope.launch(Dispatchers.IO) {
            // Stop service if running
            val intent = Intent(context, FocusService::class.java).apply {
                action = FocusService.ACTION_STOP
            }
            context.stopService(intent)

            // Clear Room DB
            db.clearAllTables()

            // Clear compliance and consent settings
            consentManager.clearAllConsent()

            withContext(Dispatchers.Main) {
                _uiState.value = RozmoraUiState(isConsentGranted = false)
                setFeedback("All private databases and consent logs deleted permanently.")
            }
        }
    }

    // --- TIME-OF-DAY ADAPTIVE STATE ---
    fun getCurrentAdaptiveState(): AdaptiveState {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 6..9 -> AdaptiveState.Morning
            in 10..17 -> AdaptiveState.Work
            else -> AdaptiveState.Evening
        }
    }

    // --- MIDNIGHT ROLLOVER OFFSET (3:00 AM sleep window) ---
    fun getNormalizedDayMillis(timestamp: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = timestamp
        cal.add(Calendar.HOUR_OF_DAY, -3) // Shifting back 3 hours
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun computeGridDays(
        tasks: List<Task>,
        habits: List<Habit>,
        habitLogs: List<HabitLog>,
        timeLogs: List<TimeLog>
    ): List<GridDay> {
        val calendar = Calendar.getInstance()
        // Find Monday of 13 weeks ago
        calendar.add(Calendar.WEEK_OF_YEAR, -13)
        calendar.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY)
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val format = SimpleDateFormat("MMMM dd, yyyy", Locale.US)
        
        return List(98) { i ->
            val dayCal = Calendar.getInstance().apply {
                timeInMillis = calendar.timeInMillis
                add(Calendar.DAY_OF_YEAR, i)
            }
            val dateMillis = dayCal.timeInMillis
            val dateFormatted = format.format(dayCal.time)

            // Filter actions matching this day (normalized by 3 AM sleep window)
            val completedTasksCount = tasks.count {
                it.isCompleted && getNormalizedDayMillis(it.createdAt) == getNormalizedDayMillis(dateMillis)
            }

            val loggedHabitsCount = habitLogs.count {
                getNormalizedDayMillis(it.dateTimestampMillis) == getNormalizedDayMillis(dateMillis) && (it.isCompleted || it.isResisted)
            }

            val trackedTimeSeconds = timeLogs.filter {
                getNormalizedDayMillis(it.startTimeMillis) == getNormalizedDayMillis(dateMillis)
            }.sumOf { it.durationMillis / 1000L }

            GridDay(
                dateMillis = dateMillis,
                activityCount = completedTasksCount + loggedHabitsCount,
                focusSeconds = trackedTimeSeconds,
                formattedDate = dateFormatted
            )
        }
    }
}
