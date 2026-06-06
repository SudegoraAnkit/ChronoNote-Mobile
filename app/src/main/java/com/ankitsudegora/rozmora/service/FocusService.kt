package com.ankitsudegora.rozmora.service

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.ankitsudegora.rozmora.MainActivity
import com.ankitsudegora.rozmora.data.db.AppDatabase
import com.ankitsudegora.rozmora.data.db.entities.TimeLog
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import java.util.*
import kotlin.math.sin

class FocusService : Service() {

    data class ServiceState(
        val isRunning: Boolean = false,
        val isPaused: Boolean = false,
        val secondsRemaining: Int = 1500, // 25 min default
        val totalSessionSeconds: Int = 1500,
        val activeTaskId: Long? = null,
        val activeTaskTitle: String? = null,
        val audioType: String = "SILENT" // "SILENT", "WHITE_NOISE", "BINAURAL"
    )

    companion object {
        private const val CHANNEL_ID = "rozmora_focus_channel"
        private const val NOTIFICATION_ID = 2001
        private const val PREFS_NAME = "rozmora_focus_prefs"
        private const val KEY_START_TIME = "session_start_timestamp"
        private const val KEY_REMAINING_SECS = "session_remaining_seconds"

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
    private lateinit var prefs: SharedPreferences

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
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

        // Edge Case 1 Resume Logic: calculate offset if app was killed
        val savedStart = prefs.getLong(KEY_START_TIME, 0L)
        val nextSeconds = if (savedStart > 0L && !isDifferentTask) {
            val deltaSecs = ((System.currentTimeMillis() - savedStart) / 1000L).toInt()
            val rem = prefs.getInt(KEY_REMAINING_SECS, totalSeconds) - deltaSecs
            rem.coerceAtLeast(0)
        } else {
            if (isDifferentTask || currentState.secondsRemaining <= 0) totalSeconds else currentState.secondsRemaining
        }

        // Save session details to survive crash/termination
        prefs.edit().apply {
            putLong(KEY_START_TIME, System.currentTimeMillis())
            putInt(KEY_REMAINING_SECS, nextSeconds)
            apply()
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

        startForeground(NOTIFICATION_ID, buildNotification())

        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive && _state.value.secondsRemaining > 0) {
                delay(1000L)
                val nextRem = _state.value.secondsRemaining - 1
                _state.value = _state.value.copy(secondsRemaining = nextRem)
                
                // Update persistent SharedPreferences reference
                prefs.edit().putInt(KEY_REMAINING_SECS, nextRem).apply()
                updateNotification()

                if (nextRem <= 0) {
                    onSessionComplete()
                }
            }
        }

        syncAudioState()
    }

    private fun pauseFocus() {
        timerJob?.cancel()
        // Reset persistent start time to stop background accumulation
        prefs.edit().remove(KEY_START_TIME).apply()
        _state.value = _state.value.copy(isRunning = false, isPaused = true)
        updateNotification()
        syncAudioState()
    }

    @OptIn(DelicateCoroutinesApi::class)
    private fun stopFocus(saveToDb: Boolean) {
        timerJob?.cancel()
        val s = _state.value
        val durationTracked = s.totalSessionSeconds - s.secondsRemaining

        // Clean SharedPreferences reference keys
        prefs.edit().remove(KEY_START_TIME).remove(KEY_REMAINING_SECS).apply()

        if (saveToDb && durationTracked > 0) {
            val taskIdToSave = s.activeTaskId
            val seconds = durationTracked
            
            // Execute DB writes in GlobalScope so service stop does not cancel operations
            GlobalScope.launch(Dispatchers.IO) {
                try {
                    val db = AppDatabase.getDatabase(applicationContext)
                    
                    // Fallback to default/first active task if user selected no specific task
                    val finalTaskId = taskIdToSave ?: db.taskDao().getActiveTasks().firstOrNull()?.firstOrNull()?.id
                    
                    if (finalTaskId != null) {
                        db.timeLogDao().insertTimeLog(
                            TimeLog(
                                taskId = finalTaskId,
                                startTimeMillis = System.currentTimeMillis() - (seconds * 1000L),
                                durationMillis = seconds * 1000L,
                                activityType = "POMODORO"
                            )
                        )

                        // Update trackedTime on target task
                        val task = db.taskDao().getTaskById(finalTaskId)
                        if (task != null) {
                            db.taskDao().updateTask(
                                task.copy(trackedTimeMillis = task.trackedTimeMillis + (seconds * 1000L))
                            )
                        }
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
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

        stopAudioSynthesis()
        audioJob = serviceScope.launch(Dispatchers.Default) {
            val sampleRate = 44100
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            )

            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .build()
                )
                .setBufferSizeInBytes(minBufferSize)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            audioTrack = track
            track.play()

            val bufferSize = 1024
            val buffer = ShortArray(bufferSize)
            var phaseLeft = 0.0
            var phaseRight = 0.0
            val lFreq = 400.0 
            val rFreq = 410.0 // 10Hz Binaural Differential
            val random = Random()

            while (isActive) {
                val currentType = _state.value.audioType
                if (currentType == "WHITE_NOISE") {
                    for (i in buffer.indices) {
                        buffer[i] = (random.nextGaussian() * 6000).toInt().coerceIn(-32768, 32767).toShort()
                    }
                } else if (currentType == "BINAURAL") {
                    for (i in 0 until buffer.size step 2) {
                        val angleL = 2.0 * Math.PI * lFreq * phaseLeft / sampleRate
                        buffer[i] = (sin(angleL) * 10000).toInt().toShort()
                        phaseLeft = (phaseLeft + 1) % sampleRate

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
            // Ignored
        }
        audioTrack = null
    }

    private fun buildNotification(): Notification {
        val s = _state.value
        val taskName = s.activeTaskTitle ?: "Focus Timer"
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

        val pauseIntent = Intent(this, FocusService::class.java).apply { action = ACTION_PAUSE }
        val pausePending = PendingIntent.getService(this, 1, pauseIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val stopIntent = Intent(this, FocusService::class.java).apply { action = ACTION_STOP }
        val stopPending = PendingIntent.getService(this, 2, stopIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val startActionIntent = Intent(this, FocusService::class.java).apply { action = ACTION_START }
        val startActionPending = PendingIntent.getService(this, 3, startActionIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Focus: $taskName")
            .setContentText("Time Remaining: $timeStr (${s.audioType})")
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
                "Rozmora Focus Timer Channel",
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
