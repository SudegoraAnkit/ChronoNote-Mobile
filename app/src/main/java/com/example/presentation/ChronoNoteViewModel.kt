package com.example.presentation

import android.app.Application
import android.content.Context
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.db.AppDatabase
import com.example.data.db.entities.*
import com.example.domain.diff.DiffEngine
import com.example.domain.diff.DiffOp
import com.example.domain.vector.SemanticEmbedder
import com.example.service.FocusService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AppTab { Dashboard, Notes, Focus, Heatmap, Trash }

data class MainUiState(
    val tasks: List<Task> = emptyList(),
    val notes: List<Note> = emptyList(),
    val trashNotes: List<Note> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val taskTagCrossRefs: List<TaskTagCrossRef> = emptyList(),
    val noteTagCrossRefs: List<NoteTagCrossRef> = emptyList(),
    val timeLogs: List<TimeLog> = emptyList(),

    // UI Interactive Selection
    val selectedNote: Note? = null,
    val noteVersions: List<NoteVersion> = emptyList(),
    val selectedVersion: NoteVersion? = null,
    val selectedVersionDiff: List<DiffOp> = emptyList(),
    val isEditingNote: Boolean = false,
    val selectedTaskForFocus: Task? = null,

    // Vectors Semantic Search
    val searchQuery: String = "",
    val searchResults: List<Pair<Note, Float>> = emptyList(),

    // Navigation and Panels
    val activeTab: AppTab = AppTab.Dashboard,
    val feedbackMessage: String? = null,

    // Statistics cached
    val completionPercentage: Float = 0f,
    val totalEstimatedTime: Long = 0,
    val totalTrackedTime: Long = 0
)

class ChronoNoteViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val taskDao = db.taskDao()
    private val noteDao = db.noteDao()
    private val tagDao = db.tagDao()
    private val timeLogDao = db.timeLogDao()

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    // Observe focus service state
    val focusServiceState = FocusService.state

    init {
        observeDatabase()
        ensureDefaultTagsExist()
    }

    private data class DbGroupOne(
        val tasks: List<Task>,
        val notes: List<Note>,
        val trashNotes: List<Note>,
        val tags: List<Tag>
    )

    private data class DbGroupTwo(
        val taskTags: List<TaskTagCrossRef>,
        val noteTags: List<NoteTagCrossRef>,
        val logs: List<TimeLog>
    )

    private fun observeDatabase() {
        viewModelScope.launch {
            val flowOne = combine(
                taskDao.getActiveTasks(),
                noteDao.getActiveNotes(),
                noteDao.getTrashNotes(),
                tagDao.getAllTags()
            ) { tasks, notes, trash, tags ->
                DbGroupOne(tasks, notes, trash, tags)
            }

            val flowTwo = combine(
                tagDao.getAllTaskTagCrossRefs(),
                tagDao.getAllNoteTagCrossRefs(),
                timeLogDao.getAllTimeLogs()
            ) { taskTags, noteTags, logs ->
                DbGroupTwo(taskTags, noteTags, logs)
            }

            combine(flowOne, flowTwo) { g1, g2 ->
                val tasks = g1.tasks
                val notes = g1.notes
                val trash = g1.trashNotes
                val tags = g1.tags
                val taskTags = g2.taskTags
                val noteTags = g2.noteTags
                val logs = g2.logs

                val projectCompletion = if (tasks.isNotEmpty()) {
                    val completed = tasks.count { it.isCompleted }
                    (completed.toFloat() / tasks.size) * 100f
                } else 0f

                val estTime = tasks.sumOf { it.estimatedTimeMillis }
                val actTime = tasks.sumOf { it.trackedTimeMillis }

                _uiState.value.copy(
                    tasks = tasks,
                    notes = notes,
                    trashNotes = trash,
                    tags = tags,
                    taskTagCrossRefs = taskTags,
                    noteTagCrossRefs = noteTags,
                    timeLogs = logs,
                    completionPercentage = projectCompletion,
                    totalEstimatedTime = estTime,
                    totalTrackedTime = actTime
                )
            }.collect { updatedState ->
                _uiState.value = updatedState
                // Re-evaluate search matching and details
                if (_uiState.value.searchQuery.isNotBlank()) {
                    runSemanticSearch(_uiState.value.searchQuery)
                }
            }
        }
    }

    private fun ensureDefaultTagsExist() {
        viewModelScope.launch(Dispatchers.IO) {
            tagDao.getAllTags().firstOrNull()?.let { existing ->
                if (existing.isEmpty()) {
                    tagDao.insertTag(Tag(name = "Personal", colorHex = "#4CAF50", iconName = "Person", isSystemTag = true))
                    tagDao.insertTag(Tag(name = "Social", colorHex = "#2196F3", iconName = "Group", isSystemTag = true))
                    tagDao.insertTag(Tag(name = "Professional", colorHex = "#FF9800", iconName = "BusinessCenter", isSystemTag = true))
                }
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.value = _uiState.value.copy(activeTab = tab)
    }

    fun setFeedback(msg: String?) {
        _uiState.value = _uiState.value.copy(feedbackMessage = msg)
    }

    // --- TASK ACTION HANDLERS ---
    fun createTask(title: String, description: String, parentTaskId: Long? = null, isProject: Boolean = false, estimatedMinutes: Long = 0, tagIds: List<Long> = emptyList()) {
        viewModelScope.launch(Dispatchers.IO) {
            val task = Task(
                title = title,
                description = description,
                parentTaskId = parentTaskId,
                isProject = isProject,
                estimatedTimeMillis = estimatedMinutes * 60 * 1000L
            )
            val taskId = taskDao.insertTask(task)
            for (tagId in tagIds) {
                tagDao.insertTaskTagCrossRef(TaskTagCrossRef(taskId, tagId))
            }
            withContext(Dispatchers.Main) {
                setFeedback("Task '$title' created successfully!")
            }
        }
    }

    fun updateTaskCompletion(task: Task, isCompleted: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            taskDao.updateTask(task.copy(isCompleted = isCompleted))
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch(Dispatchers.IO) {
            taskDao.updateTask(task)
        }
    }

    fun softDeleteTask(task: Task) {
        viewModelScope.launch(Dispatchers.IO) {
            taskDao.updateTask(task.copy(isDeleted = true, deletedAt = System.currentTimeMillis()))
            withContext(Dispatchers.Main) {
                setFeedback("Task soft-deleted to Trash.")
            }
        }
    }

    // --- NOTE ACTION HANDLERS WITH SEMANTIC VECTORS AND GIT DIFF ---
    fun selectNote(note: Note?) {
        _uiState.value = _uiState.value.copy(
            selectedNote = note,
            selectedVersion = null,
            selectedVersionDiff = emptyList(),
            isEditingNote = false
        )
        if (note != null) {
            loadNoteVersions(note.id)
        }
    }

    fun setEditing(editing: Boolean) {
        _uiState.value = _uiState.value.copy(isEditingNote = editing)
    }

    fun createNote(title: String, content: String, isTemplate: Boolean = false, tagIds: List<Long> = emptyList()) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = Note(title = title, content = content, isTemplate = isTemplate)
            val noteId = noteDao.insertNote(note)

            // Calculate and cache semantic vector embedding
            val embedding = SemanticEmbedder.embedText("$title $content")
            noteDao.insertNoteEmbedding(NoteEmbedding(noteId, embedding))

            // Create initial Git commit
            val initialDiff = DiffEngine.computeDiff("", content)
            noteDao.insertNoteVersion(
                NoteVersion(
                    noteId = noteId,
                    diffString = DiffEngine.serializeDiff(initialDiff),
                    commitHash = UUID.randomUUID().toString().substring(0, 7),
                    commitMessage = "Initial commit"
                )
            )

            // Bind Tags
            for (tagId in tagIds) {
                tagDao.insertNoteTagCrossRef(NoteTagCrossRef(noteId, tagId))
            }

            withContext(Dispatchers.Main) {
                setFeedback("Note '$title' saved offline!")
            }
        }
    }

    fun updateNote(noteId: Long, title: String, content: String, commitMessage: String = "Update note") {
        viewModelScope.launch(Dispatchers.IO) {
            val originalNote = noteDao.getNoteById(noteId) ?: return@launch
            val updatedNote = originalNote.copy(title = title, content = content, updatedAt = System.currentTimeMillis())
            noteDao.updateNote(updatedNote)

            // Re-embed
            val embedding = SemanticEmbedder.embedText("$title $content")
            noteDao.insertNoteEmbedding(NoteEmbedding(noteId, embedding))

            // Compute and record differential commit
            val diffs = DiffEngine.computeDiff(originalNote.content, content)
            noteDao.insertNoteVersion(
                NoteVersion(
                    noteId = noteId,
                    diffString = DiffEngine.serializeDiff(diffs),
                    commitHash = UUID.randomUUID().toString().substring(0, 7),
                    commitMessage = commitMessage
                )
            )

            withContext(Dispatchers.Main) {
                selectNote(updatedNote)
                setFeedback("Changes committed to history log.")
            }
        }
    }

    fun createTemplateSnapshot(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            val copy = note.copy(id = 0, title = "${note.title} (Template)", isTemplate = true, createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis())
            noteDao.insertNote(copy)
            withContext(Dispatchers.Main) {
                setFeedback("Note snapshotted as a reusable template.")
            }
        }
    }

    fun instantiateTemplate(templateNote: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            val copy = templateNote.copy(
                id = 0,
                title = templateNote.title.replace(" (Template)", "") + " Copy",
                isTemplate = false,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            val noteId = noteDao.insertNote(copy)
            val embedding = SemanticEmbedder.embedText("${copy.title} ${copy.content}")
            noteDao.insertNoteEmbedding(NoteEmbedding(noteId, embedding))

            // Seed version
            val initialDiff = DiffEngine.computeDiff("", copy.content)
            noteDao.insertNoteVersion(
                NoteVersion(
                    noteId = noteId,
                    diffString = DiffEngine.serializeDiff(initialDiff),
                    commitHash = UUID.randomUUID().toString().substring(0, 7),
                    commitMessage = "Instantiated from template"
                )
            )

            withContext(Dispatchers.Main) {
                setFeedback("Template duplicated successfully!")
            }
        }
    }

    fun softDeleteNote(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.updateNote(note.copy(isDeleted = true, deletedAt = System.currentTimeMillis()))
            withContext(Dispatchers.Main) {
                selectNote(null)
                setFeedback("Note moved to Trash Repository.")
            }
        }
    }

    fun restoreNote(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.updateNote(note.copy(isDeleted = false, deletedAt = null, updatedAt = System.currentTimeMillis()))
            withContext(Dispatchers.Main) {
                setFeedback("Note restored successfully.")
            }
        }
    }

    fun forceDeleteNote(note: Note) {
        viewModelScope.launch(Dispatchers.IO) {
            noteDao.deleteNote(note)
            withContext(Dispatchers.Main) {
                setFeedback("Note purged permanently from local database.")
            }
        }
    }

    fun purgeTrashOlderThan30Days() {
        viewModelScope.launch(Dispatchers.IO) {
            val trash = noteDao.getTrashNotes().firstOrNull() ?: emptyList()
            val thirtyDaysAgo = System.currentTimeMillis() - (30L * 24 * 60 * 60 * 1000L)
            var purgedCount = 0
            for (note in trash) {
                if ((note.deletedAt ?: 0L) < thirtyDaysAgo) {
                    noteDao.deleteNote(note)
                    purgedCount++
                }
            }
            withContext(Dispatchers.Main) {
                setFeedback("Self-purged $purgedCount trash items older than 30 days.")
            }
        }
    }

    // --- VECTOR SEARCH ---
    fun updateSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        runSemanticSearch(query)
    }

    private fun runSemanticSearch(query: String) {
        if (query.isBlank()) {
            _uiState.value = _uiState.value.copy(searchResults = emptyList())
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val queryEmbedding = SemanticEmbedder.embedText(query)
            val noteEmbeddings = db.noteDao().getAllNoteEmbeddings()

            val scoredNotes = mutableListOf<Pair<Note, Float>>()
            for (entry in noteEmbeddings) {
                val note = db.noteDao().getNoteById(entry.noteId)
                if (note != null && !note.isDeleted) {
                    val score = SemanticEmbedder.cosineSimilarity(queryEmbedding, entry.embedding)
                    // We can filter out extremely low similarity if desired, or keep all sorted
                    if (score > 0.05f) {
                        scoredNotes.add(Pair(note, score))
                    }
                }
            }

            // Sort notes descending by similarity calculation
            val sortedResults = scoredNotes.sortedByDescending { it.second }
            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(searchResults = sortedResults)
            }
        }
    }

    // --- GIT VERSIONING TIMELINE ---
    private fun loadNoteVersions(noteId: Long) {
        viewModelScope.launch {
            noteDao.getVersionsOfNote(noteId).collect { versions ->
                _uiState.value = _uiState.value.copy(noteVersions = versions)
            }
        }
    }

    fun selectVersion(version: NoteVersion?) {
        if (version == null) {
            _uiState.value = _uiState.value.copy(selectedVersion = null, selectedVersionDiff = emptyList())
            return
        }
        viewModelScope.launch(Dispatchers.Default) {
            val diffOps = DiffEngine.deserializeDiff(version.diffString)
            withContext(Dispatchers.Main) {
                _uiState.value = _uiState.value.copy(selectedVersion = version, selectedVersionDiff = diffOps)
            }
        }
    }

    fun rollbackToVersion(noteId: Long, version: NoteVersion) {
        viewModelScope.launch(Dispatchers.IO) {
            val note = noteDao.getNoteById(noteId) ?: return@launch

            // To rollback, we recreate the content by looking at the selected version snapshot.
            // A simple rollback sets the text to whatever was loaded/stored in the diff,
            // or reconstructing the historic text. Since we write delta changes in the sequence,
            // let's restore the content to the version. If storing the direct edits, a super clean way to
            // store version snapshot text is that we can reconstruct or simple store the snapshot.
            // Let's retrieve all versions after this one to undo, or simply overwrite the note content
            // with the text compiled from the diff logs, or let the user choose this diff text.
            // For robust YC execution, let's assemble the note's target content based on the text segments
            // inside the selected version's keep/add segments!
            val ops = DiffEngine.deserializeDiff(version.diffString)
            val restoredText = ops.filter { it is DiffOp.Keep || it is DiffOp.Add }.joinToString("") { it.text }

            val updatedNode = note.copy(content = restoredText, updatedAt = System.currentTimeMillis())
            noteDao.updateNote(updatedNode)

            // Save new commit rollback ledger
            val rollBackDiff = DiffEngine.computeDiff(note.content, restoredText)
            noteDao.insertNoteVersion(
                NoteVersion(
                    noteId = noteId,
                    diffString = DiffEngine.serializeDiff(rollBackDiff),
                    commitHash = UUID.randomUUID().toString().substring(0, 7),
                    commitMessage = "Rollback to commit [${version.commitHash}]"
                )
            )

            withContext(Dispatchers.Main) {
                selectNote(updatedNode)
                setFeedback("Rolled back to revision ${version.commitHash}")
            }
        }
    }

    // --- TIME TRACKING & POMODORO SYSTEM ---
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
        context.startService(intent)
        setFeedback("Focus service initialized.")
    }

    fun pausePomodoro(context: Context) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_PAUSE
        }
        context.startService(intent)
        setFeedback("Focus Session Paused.")
    }

    fun stopPomodoro(context: Context) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_STOP
        }
        context.startService(intent)
        setFeedback("Session analytics recorded in Local Storage.")
    }

    fun changeFocusAudio(context: Context, audioType: String) {
        val intent = Intent(context, FocusService::class.java).apply {
            action = FocusService.ACTION_SET_AUDIO
            putExtra(FocusService.EXTRA_AUDIO_TYPE, audioType)
        }
        context.startService(intent)
    }

    // --- EXPORT / IMPORT COPIABLE BACKUP ---
    fun generateOfflineBackupString(): String {
        return try {
            val root = JSONObject()

            // Tasks
            val taskArray = JSONArray()
            _uiState.value.tasks.forEach {
                val t = JSONObject()
                t.put("title", it.title)
                t.put("desc", it.description)
                t.put("comp", it.isCompleted)
                t.put("proj", it.isProject)
                t.put("est", it.estimatedTimeMillis)
                t.put("track", it.trackedTimeMillis)
                taskArray.put(t)
            }
            root.put("tasks", taskArray)

            // Notes
            val noteArray = JSONArray()
            _uiState.value.notes.forEach {
                val n = JSONObject()
                n.put("title", it.title)
                n.put("content", it.content)
                n.put("temp", it.isTemplate)
                noteArray.put(n)
            }
            root.put("notes", noteArray)

            root.toString(2)
        } catch (e: Exception) {
            ""
        }
    }

    fun importOfflineBackupString(jsonStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val root = JSONObject(jsonStr)

                // Clear and restored
                val taskArray = root.optJSONArray("tasks")
                if (taskArray != null) {
                    for (i in 0 until taskArray.length()) {
                        val tObj = taskArray.getJSONObject(i)
                        taskDao.insertTask(
                            Task(
                                title = tObj.getString("title"),
                                description = tObj.optString("desc", ""),
                                isCompleted = tObj.optBoolean("comp", false),
                                isProject = tObj.optBoolean("proj", false),
                                estimatedTimeMillis = tObj.optLong("est", 0L),
                                trackedTimeMillis = tObj.optLong("track", 0L)
                            )
                        )
                    }
                }

                val noteArray = root.optJSONArray("notes")
                if (noteArray != null) {
                    for (i in 0 until noteArray.length()) {
                        val nObj = noteArray.getJSONObject(i)
                        val title = nObj.getString("title")
                        val content = nObj.getString("content")
                        val temp = nObj.optBoolean("temp", false)

                        val noteId = noteDao.insertNote(Note(title = title, content = content, isTemplate = temp))

                        // Seed vectors and version
                        val embedding = SemanticEmbedder.embedText("$title $content")
                        noteDao.insertNoteEmbedding(NoteEmbedding(noteId, embedding))

                        val initialDiff = DiffEngine.computeDiff("", content)
                        noteDao.insertNoteVersion(
                            NoteVersion(
                                noteId = noteId,
                                diffString = DiffEngine.serializeDiff(initialDiff),
                                commitHash = UUID.randomUUID().toString().substring(0, 7),
                                commitMessage = "Imported from Backup file"
                            )
                        )
                    }
                }

                withContext(Dispatchers.Main) {
                    setFeedback("Backup imported successfully! Database synchronized.")
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    setFeedback("Error importing backup: Malformed JSON.")
                }
            }
        }
    }

    // --- LOCAL CUSTOM TAG CREATION ---
    fun createCustomTag(name: String, colorHex: String) {
        viewModelScope.launch(Dispatchers.IO) {
            tagDao.insertTag(Tag(name = name, colorHex = colorHex, iconName = "Label"))
            withContext(Dispatchers.Main) {
                setFeedback("Tag '$name' added dynamically to Workspace.")
            }
        }
    }
}
