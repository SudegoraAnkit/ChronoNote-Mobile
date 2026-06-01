package com.example.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.data.db.AppDatabase
import com.example.data.db.entities.TimeLog
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.*
import kotlin.math.sin

class FocusService : Service() {

    data class ServiceState(
        val isRunning: Boolean = false,
        val isPaused: Boolean = false,
        val secondsRemaining: Int = 1500, // Default 25 min
        val totalSessionSeconds: Int = 1500,
        val activeTaskId: Long? = null,
        val activeTaskTitle: String? = null,
        val audioType: String = "SILENT" // "SILENT", "WHITE_NOISE", "BINAURAL"
    )

    companion object {
        private const val CHANNEL_ID = "chrono_note_focus_channel"
        private const val NOTIFICATION_ID = 2001

        const val ACTION_START = "ACTION_START"
        const val ACTION_PAUSE = "ACTION_PAUSE"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_SET_AUDIO = "ACTION_SET_AUDIO"

        const val EXTRA_TASK_ID = "EXTRA_TASK_ID"
        const val EXTRA_TASK_TITLE = "EXTRA_TASK_TITLE"
        const val EXTRA_TOTAL_SECONDS = "EXTRA_TOTAL_SECONDS"
        const val EXTRA_AUDIO_TYPE = "EXTRA_AUDIO_TYPE"

        private val _state = MutableStateFlow(ServiceState())
        val state: StateFlow<ServiceState> = _state.asStateFlow()
    }

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null
    private var audioJob: Job? = null
    private var audioTrack: AudioTrack? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action
        when (action) {
            ACTION_START -> {
                val taskId = intent.getLongExtra(EXTRA_TASK_ID, -1L).takeIf { it != -1L }
                val taskTitle = intent.getStringExtra(EXTRA_TASK_TITLE)
                val totalSeconds = intent.getIntExtra(EXTRA_TOTAL_SECONDS, 1500)
                startFocus(taskId, taskTitle, totalSeconds)
            }
            ACTION_PAUSE -> pauseFocus()
            ACTION_STOP -> stopFocus(saveToDb = true)
            ACTION_SET_AUDIO -> {
                val audioType = intent.getStringExtra(EXTRA_AUDIO_TYPE) ?: "SILENT"
                setAudio(audioType)
            }
        }
        return START_NOT_STICKY
    }

    private fun startFocus(taskId: Long?, taskTitle: String?, totalSeconds: Int) {
        val currentState = _state.value
        val isDifferentTask = taskId != currentState.activeTaskId

        val nextSeconds = if (isDifferentTask || currentState.secondsRemaining <= 0) {
            totalSeconds
        } else {
            currentState.secondsRemaining
        }

        _state.value = ServiceState(
            isRunning = true,
            isPaused = false,
            secondsRemaining = nextSeconds,
            totalSessionSeconds = totalSeconds,
            activeTaskId = taskId,
            activeTaskTitle = taskTitle,
            audioType = currentState.audioType
        )

        // Show Foreground Notification
        startForeground(NOTIFICATION_ID, buildNotification())

        // Start Timer loop
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && _state.value.secondsRemaining > 0) {
                delay(1000L)
                val nextRem = _state.value.secondsRemaining - 1
                _state.value = _state.value.copy(secondsRemaining = nextRem)
                updateNotification()

                // Save incrementally or complete
                if (nextRem <= 0) {
                    onSessionComplete()
                }
            }
        }

        // Keep audio in sync
        syncAudioState()
    }

    private fun pauseFocus() {
        timerJob?.cancel()
        _state.value = _state.value.copy(isRunning = false, isPaused = true)
        updateNotification()
        syncAudioState()
    }

    private fun stopFocus(saveToDb: Boolean) {
        timerJob?.cancel()
        val s = _state.value
        val durationTracked = s.totalSessionSeconds - s.secondsRemaining

        if (saveToDb && s.activeTaskId != null && durationTracked > 0) {
            val taskId = s.activeTaskId
            val seconds = durationTracked
            serviceScope.launch(Dispatchers.IO) {
                val db = AppDatabase.getDatabase(applicationContext)
                db.timeLogDao().insertTimeLog(
                    TimeLog(
                        taskId = taskId,
                        startTimeMillis = System.currentTimeMillis() - (seconds * 1000L),
                        durationMillis = seconds * 1000L,
                        activityType = "POMODORO"
                    )
                )

                // Update total tracked time on task
                val task = db.taskDao().getTaskById(taskId)
                if (task != null) {
                    db.taskDao().updateTask(
                        task.copy(trackedTimeMillis = task.trackedTimeMillis + (seconds * 1000L))
                    )
                }
            }
        }

        _state.value = ServiceState()
        syncAudioState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun setAudio(audioType: String) {
        _state.value = _state.value.copy(audioType = audioType)
        if (_state.value.isRunning) {
            syncAudioState()
        }
    }

    private suspend fun onSessionComplete() {
        stopFocus(saveToDb = true)
        // Trigger completion sound/vibration
        val triggerIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, triggerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val completedNotification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Focus Session Complete!")
            .setContentText("Great job completing your focus block.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .build()

        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID + 1, completedNotification)
    }

    private fun syncAudioState() {
        val s = _state.value
        val shouldPlay = s.isRunning && s.audioType != "SILENT"

        if (!shouldPlay) {
            stopAudioSynthesis()
            return
        }

        // Start Audio synthesis thread/job
        stopAudioSynthesis()
        audioJob = serviceScope.launch(Dispatchers.Default) {
            val sampleRate = 44100
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val track = AudioTrack(
                AudioManager.STREAM_MUSIC,
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufferSize,
                AudioTrack.MODE_STREAM
            )
            audioTrack = track
            track.play()

            val bufferSize = 1024
            val buffer = ShortArray(bufferSize)
            var phaseLeft = 0.0
            var phaseRight = 0.0
            val lFreq = 400.0 // Left Ear Frequency
            val rFreq = 410.0 // Right Ear Frequency (10Hz Binaural Differential)
            val random = Random()

            while (isActive) {
                val currentType = _state.value.audioType
                if (currentType == "WHITE_NOISE") {
                    for (i in buffer.indices) {
                        buffer[i] = (random.nextGaussian() * 6000).toInt().coerceIn(-32768, 32767).toShort()
                    }
                } else if (currentType == "BINAURAL") {
                    for (i in 0 until buffer.size step 2) {
                        // Left channel
                        val angleL = 2.0 * Math.PI * lFreq * phaseLeft / sampleRate
                        buffer[i] = (sin(angleL) * 10000).toInt().toShort()
                        phaseLeft = (phaseLeft + 1) % sampleRate

                        // Right channel
                        val angleR = 2.0 * Math.PI * rFreq * phaseRight / sampleRate
                        buffer[i + 1] = (sin(angleR) * 10000).toInt().toShort()
                        phaseRight = (phaseRight + 1) % sampleRate
                    }
                } else {
                    break
                }
                track.write(buffer, 0, buffer.size)
            }
        }
    }

    private fun stopAudioSynthesis() {
        audioJob?.cancel()
        audioJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            // Safe ignore
        }
        audioTrack = null
    }

    private fun buildNotification(): Notification {
        val s = _state.value
        val taskName = s.activeTaskTitle ?: "Focus Session"
        val min = s.secondsRemaining / 60
        val sec = s.secondsRemaining % 60
        val timeStr = String.format("%02d:%02d", min, sec)

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Notification Actions
        val pauseIntent = Intent(this, FocusService::class.java).apply { action = ACTION_PAUSE }
        val pausePending = PendingIntent.getService(this, 1, pauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val stopIntent = Intent(this, FocusService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(this, 2, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val startActionIntent = Intent(this, FocusService::class.java).apply { action = ACTION_START }
        val startActionPending = PendingIntent.getService(this, 3, startActionIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Focus: $taskName")
            .setContentText("Remaining: $timeStr (${s.audioType})")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOnlyAlertOnce(true)
            .setContentIntent(pendingIntent)
            .setOngoing(true)

        if (s.isRunning) {
            builder.addAction(android.R.drawable.ic_media_pause, "Pause", pausePending)
        } else {
            builder.addAction(android.R.drawable.ic_media_play, "Resume", startActionPending)
        }
        builder.addAction(android.R.drawable.ic_menu_close_clear_cancel, "Stop", stopPending)

        return builder.build()
    }

    private fun updateNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "ChronoNote Focus Channel",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    override fun onDestroy() {
        stopAudioSynthesis()
        timerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }
}
