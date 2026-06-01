package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.db.converters.Converters
import com.example.data.db.dao.*
import com.example.data.db.entities.*

@Database(
    entities = [
        Task::class,
        Note::class,
        Tag::class,
        TaskTagCrossRef::class,
        NoteTagCrossRef::class,
        TimeLog::class,
        NoteVersion::class,
        NoteEmbedding::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun noteDao(): NoteDao
    abstract fun tagDao(): TagDao
    abstract fun timeLogDao(): TimeLogDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "chrono_note_db"
                )
                .fallbackToDestructiveMigration() // Useful for prototyping/development updates
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
