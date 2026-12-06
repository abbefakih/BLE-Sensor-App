package com.example.ble_sensor_application.data

import com.example.ble_sensor_application.domain.AngleSample
import kotlinx.coroutines.flow.Flow

/**
 * Interface abstracting the underlying hardware sensor (Internal phone IMU vs Polar Verity Sense).
 * This allows the ViewModel to remain ignorant of hardware specifics.
 */
interface SensorRepository {

    /**
     * Start the sensor stream and yield calculated angles.
     */
    fun startStreaming(): Flow<AngleSample>

    /**
     * Stop the active sensor stream.
     */
    suspend fun stopStreaming()

    /**
     * Connect to an external device (e.g. Polar Verity Sense).
     * For internal sensors, this might be a no-op or immediate success.
     */
    suspend fun connect(identifier: String? = null)

    /**
     * Disconnect from the external device.
     */
    suspend fun disconnect()
}
