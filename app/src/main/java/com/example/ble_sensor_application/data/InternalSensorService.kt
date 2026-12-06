/*package com.example.ble_sensor_application.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.ElevationCalculator
import com.example.ble_sensor_application.domain.SensorError
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Implementation of SensorRepository using Android's internal SensorManager.
 */
class InternalSensorService(context: Context) : SensorRepository {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val calculator = ElevationCalculator()

    // Filter constants (Can be tuned later for optimal performance)
    private val ewmaAlpha = 0.1f
    private val compAlpha = 0.05f

    override fun startStreaming(): Flow<AngleSample> = callbackFlow {
        calculator.reset()

        var latestAx = 0f
        var latestAy = 0f
        var latestAz = 0f
        var previousTimestamp = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return

                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        // Store latest accelerometer readings
                        latestAx = event.values[0]
                        latestAy = event.values[1]
                        latestAz = event.values[2]
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        // We use the gyroscope event to trigger the calculation since we need both.
                        // Wait until we have a valid previous timestamp
                        if (previousTimestamp == 0L) {
                            previousTimestamp = event.timestamp
                            return
                        }

                        val gx = Math.toDegrees(event.values[0].toDouble()).toFloat() // Convert rad/s to deg/s

                        // Calculate time delta in seconds
                        val dt = (event.timestamp - previousTimestamp) / 1_000_000_000.0f
                        previousTimestamp = event.timestamp

                        val algo1 = calculator.calculateEwmaAngle(latestAx, latestAy, latestAz, ewmaAlpha)
                        val algo2 = calculator.calculateComplementaryAngle(latestAx, latestAy, latestAz, gx, dt, compAlpha)

                        val sample = AngleSample(
                            timestamp = event.timestamp,
                            algo1Angle = algo1,
                            algo2Angle = algo2,
                            ax = latestAx,
                            ay = latestAy,
                            az = latestAz
                        )

                        trySend(sample)
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // Not used
            }
        }

        if (accelerometer == null || gyroscope == null) {
            close(SensorError.UnknownError("Device lacks necessary sensors"))
            return@callbackFlow
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        sensorManager.registerListener(listener, gyroscope, SensorManager.SENSOR_DELAY_GAME)

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    override suspend fun stopStreaming() {
        // Handled automatically by flow cancellation (awaitClose)
    }

    override suspend fun connect(identifier: String?) {
        // Internal sensors are always connected.
    }

    override suspend fun disconnect() {
        // No-op for internal sensors.
    }
}*/

package com.example.ble_sensor_application.data

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.ElevationCalculator
import com.example.ble_sensor_application.domain.SensorError
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Implementation of SensorRepository using Android's internal SensorManager.
 * Falls back to accelerometer-only updates if the device lacks a physical gyroscope.
 */
class InternalSensorService(context: Context) : SensorRepository {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gyroscope = sensorManager.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    private val calculator = ElevationCalculator()

    // Filter constants (Can be tuned later for optimal performance)
    private val ewmaAlpha = 0.1f
    private val compAlpha = 0.05f

    override fun startStreaming(): Flow<AngleSample> = callbackFlow {
        if (accelerometer == null) {
            close(SensorError.UnknownError("Device lacks an accelerometer"))
            return@callbackFlow
        }

        calculator.reset()

        var latestAx = 0f
        var latestAy = 0f
        var latestAz = 0f
        var previousTimestamp = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent?) {
                event ?: return

                when (event.sensor.type) {
                    Sensor.TYPE_ACCELEROMETER -> {
                        // Store latest accelerometer readings
                        latestAx = event.values[0]
                        latestAy = event.values[1]
                        latestAz = event.values[2]

                        // If device has no gyroscope, trigger sample emission from accelerometer
                        if (gyroscope == null) {
                            val algo1 = calculator.calculateEwmaAngle(latestAx, latestAy, latestAz, ewmaAlpha)
                            val algo2 = calculator.calculateComplementaryAngle(latestAx, latestAy, latestAz, 0f, 0f, compAlpha)

                            trySend(
                                AngleSample(
                                    timestamp = event.timestamp,
                                    algo1Angle = algo1,
                                    algo2Angle = algo2,
                                    ax = latestAx,
                                    ay = latestAy,
                                    az = latestAz
                                )
                            )
                        }
                    }
                    Sensor.TYPE_GYROSCOPE -> {
                        // Wait until we have a valid previous timestamp
                        if (previousTimestamp == 0L) {
                            previousTimestamp = event.timestamp
                            return
                        }

                        val gx = Math.toDegrees(event.values[0].toDouble()).toFloat() // Convert rad/s to deg/s

                        // Calculate time delta in seconds
                        val dt = (event.timestamp - previousTimestamp) / 1_000_000_000.0f
                        previousTimestamp = event.timestamp

                        val algo1 = calculator.calculateEwmaAngle(latestAx, latestAy, latestAz, ewmaAlpha)
                        val algo2 = calculator.calculateComplementaryAngle(latestAx, latestAy, latestAz, gx, dt, compAlpha)

                        trySend(
                            AngleSample(
                                timestamp = event.timestamp,
                                algo1Angle = algo1,
                                algo2Angle = algo2,
                                ax = latestAx,
                                ay = latestAy,
                                az = latestAz
                            )
                        )
                    }
                }
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                // Not used
            }
        }

        sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
        gyroscope?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    override suspend fun stopStreaming() {
        // Handled automatically by flow cancellation (awaitClose)
    }

    override suspend fun connect(identifier: String?) {
        // Internal sensors are always connected.
    }

    override suspend fun disconnect() {
        // No-op for internal sensors.
    }
}

