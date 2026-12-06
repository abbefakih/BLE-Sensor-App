package com.example.ble_sensor_application.domain

/**
 * Represents a single calculated elevation angle sample at a specific point in time.
 *
 * @param timestamp The time the sample was recorded, usually in nanoseconds or milliseconds.
 * @param algo1Angle The angle calculated using Algorithm 1 (Accelerometer + EWMA Filter).
 * @param algo2Angle The angle calculated using Algorithm 2 (Accelerometer + Gyroscope + Complementary Filter).
 */
data class AngleSample(
    val timestamp: Long,
    val algo1Angle: Float,
    val algo2Angle: Float,
    val ax: Float = 0f,
    val ay: Float = 0f,
    val az: Float = 0f
)





