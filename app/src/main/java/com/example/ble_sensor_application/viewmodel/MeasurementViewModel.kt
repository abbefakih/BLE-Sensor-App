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
import com.example.ble_sensor_application.data.db.ImportedCsvEntity
import com.example.ble_sensor_application.data.db.ImportedCsvSampleEntity


class MeasurementViewModel(
    private val application: Application
) : AndroidViewModel(application) {

    private val database = AppDatabase.getDatabase(application)

    private val _uiState = MutableStateFlow<MeasurementUiState>(MeasurementUiState.Idle())
    val uiState: StateFlow<MeasurementUiState> = _uiState.asStateFlow()

    private val _selectedSource = MutableStateFlow(SensorSource.POLAR_BLE)
    val selectedSource: StateFlow<SensorSource> = _selectedSource.asStateFlow()

    /* private val _allSessions = MutableStateFlow<List<SessionEntity>>(emptyList())
    val allSessions: StateFlow<List<SessionEntity>> = _allSessions.asStateFlow() */

    private var observeSessionJob: Job? = null
    private var latestRecordedSamples: List<AngleSample> = emptyList()
    private val _allSessions = MutableStateFlow<List<SessionEntity>>(emptyList())
    val allSessions: StateFlow<List<SessionEntity>> = _allSessions.asStateFlow()

    // 1. Add this StateFlow right below _allSessions:
    private val _allImportedCsvFiles = MutableStateFlow<List<ImportedCsvEntity>>(emptyList())
    val allImportedCsvFiles: StateFlow<List<ImportedCsvEntity>> = _allImportedCsvFiles.asStateFlow()
    private val _pendingImport = MutableStateFlow<Pair<String, List<AngleSample>>?>(null)
    val pendingImport: StateFlow<Pair<String, List<AngleSample>>?> = _pendingImport.asStateFlow()

    private val _showSaveImportDialog = MutableStateFlow(false)
    val showSaveImportDialog: StateFlow<Boolean> = _showSaveImportDialog.asStateFlow()

    init {
        viewModelScope.launch {
            database.sensorDao().getAllSessions().collectLatest { sessions ->
                _allSessions.value = sessions
                // We only want the UI to claim "hasRecordedData" if we actually have latestRecordedSamples
                // in memory from THIS session. 
                // We do not want to show the Export button for historical sessions on the Live screen.
                if (!RecordingService.isRecording.value) {
                    val hasData = latestRecordedSamples.isNotEmpty()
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
                    val hasData = latestRecordedSamples.isNotEmpty()
                    _uiState.value = MeasurementUiState.Idle(hasRecordedData = hasData)
                }
            }
        }

        // 2. Add this collector inside init { ... }:
        viewModelScope.launch {
            database.sensorDao().getAllImportedCsvFiles().collectLatest { files ->
                _allImportedCsvFiles.value = files
            }
        }
    }

    fun setPendingImport(fileName: String, samples: List<AngleSample>) {
        _pendingImport.value = fileName to samples
        _showSaveImportDialog.value = false
    }

    fun requestSaveImportPrompt() {
        if (_pendingImport.value != null) {
            _showSaveImportDialog.value = true
        }
    }

    fun confirmSavePendingImport() {
        val pending = _pendingImport.value ?: return
        saveImportedCsv(pending.first, pending.second)
        _showSaveImportDialog.value = false
        _pendingImport.value = null
    }

    fun dismissPendingImport() {
        _showSaveImportDialog.value = false
        _pendingImport.value = null
    }

    private fun observeActiveSession() {
        observeSessionJob?.cancel()
        observeSessionJob = viewModelScope.launch {
            RecordingService.activeSessionId.collectLatest { sessionId ->
                if (sessionId != null) {
                    database.sensorDao().getSamplesForSession(sessionId).collectLatest { sampleEntities ->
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
        
        // Force state to Connecting immediately to disable Start button
        _uiState.value = MeasurementUiState.Connecting 
        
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

    fun deleteSession(sessionId: Long) {
        viewModelScope.launch {
            database.sensorDao().deleteSamplesForSession(sessionId)
            database.sensorDao().deleteSession(sessionId)
            latestRecordedSamples = emptyList()
        }
    }

    fun clearAllSessions() {
        viewModelScope.launch {
            database.sensorDao().deleteAllSamples()
            database.sensorDao().deleteAllSessions()
            database.sensorDao().deleteAllImportedCsvFiles()
            latestRecordedSamples = emptyList()
            if (!RecordingService.isRecording.value) {
                _uiState.value = MeasurementUiState.Idle(hasRecordedData = false)
            }
        }
    }


    fun saveImportedCsv(fileName: String, samples: List<AngleSample>) {
        if (samples.isEmpty()) return
        viewModelScope.launch {
            val importId = database.sensorDao().insertImportedCsv(
                ImportedCsvEntity(fileName = fileName)
            )
            val entities = samples.map { s ->
                ImportedCsvSampleEntity(
                    importId = importId,
                    timestampNs = s.timestamp,
                    algo1Angle = s.algo1Angle,
                    algo2Angle = s.algo2Angle,
                    ax = s.ax,
                    ay = s.ay,
                    az = s.az
                )
            }
            database.sensorDao().insertImportedCsvSamples(entities)
        }
    }

    fun deleteImportedCsv(importId: Long) {
        viewModelScope.launch {
            database.sensorDao().deleteImportedCsv(importId)
        }
    }

    suspend fun getSamplesForSession(sessionId: Long): List<AngleSample> {
        return database.sensorDao().getSamplesForSessionSync(sessionId).map { it.toDomain() }
    }

    suspend fun getSamplesForImportedCsv(importId: Long): List<AngleSample> {
        return database.sensorDao().getSamplesForImportedCsvSync(importId).map { it.toDomain() }
    }



    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MeasurementViewModel(application) as T
        }
    }
}
