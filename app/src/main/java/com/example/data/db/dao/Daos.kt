package com.example.data.db.dao

import androidx.room.*
import com.example.data.db.entities.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun getActiveTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun getTrashTasks(): Flow<List<Task>>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): Task?

    @Query("SELECT * FROM tasks WHERE parentTaskId = :parentTaskId AND isDeleted = 0")
    suspend fun getSubtasksSync(parentTaskId: Long): List<Task>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: Task): Long

    @Update
    suspend fun updateTask(task: Task)

    @Delete
    suspend fun deleteTask(task: Task)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    fun getActiveNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun getTrashNotes(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Long): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    // Note Embedding Operations
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteEmbedding(embedding: NoteEmbedding)

    @Query("SELECT * FROM note_embeddings WHERE noteId = :noteId")
    suspend fun getNoteEmbedding(noteId: Long): NoteEmbedding?

    @Query("SELECT * FROM note_embeddings")
    suspend fun getAllNoteEmbeddings(): List<NoteEmbedding>

    // Note Versioning Operations
    @Query("SELECT * FROM note_versions WHERE noteId = :noteId ORDER BY timestamp DESC")
    fun getVersionsOfNote(noteId: Long): Flow<List<NoteVersion>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteVersion(version: NoteVersion): Long
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun getAllTags(): Flow<List<Tag>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTag(tag: Tag): Long

    @Delete
    suspend fun deleteTag(tag: Tag)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTaskTagCrossRef(crossRef: TaskTagCrossRef)

    @Query("DELETE FROM task_tag_cross_refs WHERE taskId = :taskId")
    suspend fun deleteTaskTagCrossRefs(taskId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNoteTagCrossRef(crossRef: NoteTagCrossRef)

    @Query("DELETE FROM note_tag_cross_refs WHERE noteId = :noteId")
    suspend fun deleteNoteTagCrossRefs(noteId: Long)

    @Query("SELECT * FROM tags INNER JOIN task_tag_cross_refs ON tags.id = task_tag_cross_refs.tagId WHERE task_tag_cross_refs.taskId = :taskId")
    fun getTagsForTask(taskId: Long): Flow<List<Tag>>

    @Query("SELECT * FROM tags INNER JOIN note_tag_cross_refs ON tags.id = note_tag_cross_refs.tagId WHERE note_tag_cross_refs.noteId = :noteId")
    fun getTagsForNote(noteId: Long): Flow<List<Tag>>

    @Query("SELECT * FROM task_tag_cross_refs")
    fun getAllTaskTagCrossRefs(): Flow<List<TaskTagCrossRef>>

    @Query("SELECT * FROM note_tag_cross_refs")
    fun getAllNoteTagCrossRefs(): Flow<List<NoteTagCrossRef>>
}

@Dao
interface TimeLogDao {
    @Query("SELECT * FROM time_logs ORDER BY startTimeMillis DESC")
    fun getAllTimeLogs(): Flow<List<TimeLog>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTimeLog(timeLog: TimeLog)

    @Delete
    suspend fun deleteTimeLog(timeLog: TimeLog)
}
