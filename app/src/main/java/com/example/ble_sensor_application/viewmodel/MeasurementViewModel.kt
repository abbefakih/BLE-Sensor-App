package com.example.ble_sensor_application.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ble_sensor_application.data.RecordingService
import com.example.ble_sensor_application.data.db.AppDatabase
import com.example.ble_sensor_application.data.db.SessionEntity
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.SensorSource
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

class MeasurementViewModel(
    private val application: Application
) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)

    private val _uiState = MutableStateFlow<MeasurementUiState>(MeasurementUiState.Idle())
    val uiState: StateFlow<MeasurementUiState> = _uiState.asStateFlow()

    private val _selectedSource = MutableStateFlow(SensorSource.POLAR_BLE)
    val selectedSource: StateFlow<SensorSource> = _selectedSource.asStateFlow()

    private val _allSessions = MutableStateFlow<List<SessionEntity>>(emptyList())
    val allSessions: StateFlow<List<SessionEntity>> = _allSessions.asStateFlow()

    private var observeSessionJob: Job? = null
    private var latestRecordedSamples: List<AngleSample> = emptyList()

    init {
        viewModelScope.launch {
            database.sensorDao().getAllSessions().collectLatest { sessions ->
                _allSessions.value = sessions
                if (!RecordingService.isRecording.value) {
                    val hasData = latestRecordedSamples.isNotEmpty() || sessions.isNotEmpty()
                    _uiState.value = MeasurementUiState.Idle(hasRecordedData = hasData)
                }
            }
        }

        viewModelScope.launch {
            RecordingService.isRecording.collectLatest { isRecording ->
                if (isRecording) {
                    latestRecordedSamples = emptyList()
                    _selectedSource.value = RecordingService.currentSource.value
                    _uiState.value = MeasurementUiState.Connecting
                    observeActiveSession()
                } else {
                    observeSessionJob?.cancel()
                    val hasData = latestRecordedSamples.isNotEmpty() || _allSessions.value.isNotEmpty()
                    _uiState.value = MeasurementUiState.Idle(hasRecordedData = hasData)
                }
            }
        }
    }

    private fun observeActiveSession() {
        observeSessionJob?.cancel()
        observeSessionJob = viewModelScope.launch {
            database.sensorDao().getAllSessions().collectLatest { sessions ->
                val newestSession = sessions.maxByOrNull { it.sessionId }
                if (newestSession != null && RecordingService.isRecording.value) {
                    database.sensorDao().getSamplesForSession(newestSession.sessionId).collectLatest { sampleEntities ->
                        if (sampleEntities.isNotEmpty()) {
                            val domainSamples = sampleEntities.map { it.toDomain() }
                            latestRecordedSamples = domainSamples
                            _uiState.value = MeasurementUiState.Recording(
                                latestSample = domainSamples.last(),
                                sessionData = domainSamples
                            )
                        }
                    }
                }
            }
        }
    }

    /**
     * Returns the just-recorded session samples immediately if available,
     * or falls back to querying the newest session in Room.
     */
    suspend fun getLatestSessionData(): List<AngleSample> {
        if (latestRecordedSamples.isNotEmpty()) {
            return latestRecordedSamples
        }
        val sessions = database.sensorDao().getAllSessions().firstOrNull() ?: return emptyList()
        val newestSession = sessions.maxByOrNull { it.sessionId } ?: return emptyList()
        return database.sensorDao().getSamplesForSessionSync(newestSession.sessionId)
            .map { it.toDomain() }
    }

    fun toggleSource() {
        if (_uiState.value is MeasurementUiState.Recording || _uiState.value is MeasurementUiState.Connecting) return
        _selectedSource.value = if (_selectedSource.value == SensorSource.INTERNAL) {
            SensorSource.POLAR_BLE
        } else {
            SensorSource.INTERNAL
        }
    }

    fun startRecording() {
        if (_uiState.value !is MeasurementUiState.Idle && _uiState.value !is MeasurementUiState.Error) {
            return
        }
        val intent = Intent(application, RecordingService::class.java).apply {
            action = RecordingService.ACTION_START
            putExtra(RecordingService.EXTRA_SOURCE, _selectedSource.value.name)
        }
        application.startForegroundService(intent)
    }

    fun stopRecording() {
        val intent = Intent(application, RecordingService::class.java).apply {
            action = RecordingService.ACTION_STOP
        }
        application.startService(intent)
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeasurementViewModel(application) as T
        }
    }
}
