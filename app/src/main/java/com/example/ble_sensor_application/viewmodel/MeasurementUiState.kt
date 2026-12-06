package com.example.ble_sensor_application.viewmodel

import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.SensorError

/**
 * Represents the current state of the measurement session for the UI to consume.
 */
sealed class MeasurementUiState {
    data class Idle(val hasRecordedData: Boolean = false) : MeasurementUiState()
    object Connecting : MeasurementUiState()
    data class Recording(
        val latestSample: AngleSample,
        val sessionData: List<AngleSample> // Used for drawing the live graph
    ) : MeasurementUiState()
    data class Error(val error: SensorError) : MeasurementUiState()
}
