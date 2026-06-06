package com.ankitsudegora.rozmora.data.db.entities

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["parentTaskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["parentTaskId"])]
)
data class Task(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val parentTaskId: Long? = null,
    val title: String,
    val description: String = "",
    val isCompleted: Boolean = false,
    val isProject: Boolean = false,
    val estimatedTimeMillis: Long = 0,
    val trackedTimeMillis: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "time_logs",
    foreignKeys = [
        ForeignKey(
            entity = Task::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["taskId"])]
)
data class TimeLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val startTimeMillis: Long,
    val durationMillis: Long,
    val activityType: String
)

@Entity(tableName = "habits")
data class Habit(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val isGoodHabit: Boolean = true,
    val targetDaysPerWeek: Int = 7,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = Habit::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId"])]
)
data class HabitLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateTimestampMillis: Long,
    val isResisted: Boolean = false,
    val isLapsed: Boolean = false,
    val isCompleted: Boolean = false
)
