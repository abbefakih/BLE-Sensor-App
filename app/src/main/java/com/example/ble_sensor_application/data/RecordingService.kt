package com.example.ble_sensor_application.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.ble_sensor_application.MainActivity
import com.example.ble_sensor_application.data.db.AngleSampleEntity
import com.example.ble_sensor_application.data.db.AppDatabase
import com.example.ble_sensor_application.data.db.SessionEntity
import com.example.ble_sensor_application.domain.SensorSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RecordingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private var recordingJob: Job? = null
    private lateinit var repository: SensorRepository
    private lateinit var database: AppDatabase
    private var currentSessionId: Long? = null

    override fun onCreate() {
        super.onCreate()
        database = AppDatabase.getDatabase(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                val sourceString = intent.getStringExtra(EXTRA_SOURCE) ?: SensorSource.INTERNAL.name
                val source = SensorSource.valueOf(sourceString)
                startRecording(source)
            }
            ACTION_STOP -> stopRecording()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(source: SensorSource) {
        if (recordingJob != null) return

        val notification = createNotification()
        startForeground(NOTIFICATION_ID, notification)

        _isRecording.value = true
        _currentSource.value = source

        repository = if (source == SensorSource.INTERNAL) {
            InternalSensorService(applicationContext)
        } else {
            PolarBLEService(applicationContext)
        }

        recordingJob = serviceScope.launch {
            try {
                // 1. Create a new session in the database
                val newSessionId = database.sensorDao().insertSession(SessionEntity(sensorSource = source))
                currentSessionId = newSessionId
                _activeSessionId.value = newSessionId

                // 2. Connect and start streaming
                if (source == SensorSource.POLAR_BLE) {
                    repository.connect(null) // Auto-scan
                } else {
                    repository.connect()
                }

                repository.startStreaming().collect { sample ->
                    // 3. Write each sample to the DB
                    currentSessionId?.let { sid ->
                        database.sensorDao().insertSample(
                            AngleSampleEntity(
                                sessionId = sid,
                                timestampNs = sample.timestamp,
                                algo1Angle = sample.algo1Angle,
                                algo2Angle = sample.algo2Angle,
                                ax = sample.ax,
                                ay = sample.ay,
                                az = sample.az
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
                stopRecording()
            }
        }
    }

    private fun stopRecording() {
        _isRecording.value = false
        _activeSessionId.value = null
        val jobToCancel = recordingJob
        recordingJob = null

        serviceScope.launch {
            // Wait for the streaming flow to cancel and trigger awaitClose cleanup first
            jobToCancel?.cancelAndJoin()

            if (::repository.isInitialized) {
                try {
                    repository.stopStreaming()
                    repository.disconnect()
                } catch (_: Exception) { }
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }


    private fun createNotification(): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Recording Sensor Data")
            .setContentText("Shoulder elevation is being monitored in the background.")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentIntent(pendingIntent)
            .setOngoing(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Sensor Recording",
            NotificationManager.IMPORTANCE_LOW
        )
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_ID = "SensorRecordingChannel"
        private const val NOTIFICATION_ID = 1

        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val EXTRA_SOURCE = "EXTRA_SOURCE"

        private val _isRecording = MutableStateFlow(false)
        val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

        private val _currentSource = MutableStateFlow(SensorSource.INTERNAL)
        val currentSource: StateFlow<SensorSource> = _currentSource.asStateFlow()
        
        private val _activeSessionId = MutableStateFlow<Long?>(null)
        val activeSessionId: StateFlow<Long?> = _activeSessionId.asStateFlow()
    }
}
