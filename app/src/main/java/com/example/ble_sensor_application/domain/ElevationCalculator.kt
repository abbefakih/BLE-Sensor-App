package com.example.ble_sensor_application.domain

import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.sqrt

class ElevationCalculator {

    private var previousAlgo1Angle: Float = 0f
    private var isFirstAlgo1Sample: Boolean = true

    private var previousAlgo2Angle: Float = 0f
    private var isFirstAlgo2Sample: Boolean = true

    fun calculateEwmaAngle(ax: Float, ay: Float, az: Float, alpha: Float): Float {
        if (ax == 0f && ay == 0f && az == 0f) return previousAlgo1Angle

        val horizontalMagnitude = sqrt((ax * ax + az * az).toDouble())
        val rawAngleRad = atan2(horizontalMagnitude, abs(ay.toDouble()))
        val rawAngleDeg = Math.toDegrees(rawAngleRad).toFloat().coerceIn(0f, 90f)

        val filteredAngle = if (isFirstAlgo1Sample) {
            isFirstAlgo1Sample = false
            rawAngleDeg
        } else {
            (alpha * rawAngleDeg) + ((1f - alpha) * previousAlgo1Angle)
        }

        previousAlgo1Angle = filteredAngle
        return filteredAngle
    }

    fun calculateComplementaryAngle(
        ax: Float, ay: Float, az: Float,
        gx: Float, dt: Float, alpha: Float
    ): Float {
        if (dt <= 0f || isFirstAlgo2Sample) {
            isFirstAlgo2Sample = false
            val initialAngle = calculateEwmaAngle(ax, ay, az, 1.0f)
            previousAlgo2Angle = initialAngle
            return initialAngle
        }

        val horizontalMagnitude = sqrt((ax * ax + az * az).toDouble())
        val rawAccAngleRad = atan2(horizontalMagnitude, abs(ay.toDouble()))
        val rawAccAngleDeg = Math.toDegrees(rawAccAngleRad).toFloat().coerceIn(0f, 90f)

        val gyroDeltaAngle = gx * dt
        val gyroIntegratedAngle = previousAlgo2Angle + gyroDeltaAngle

        val fusedAngle = ((alpha * rawAccAngleDeg) + ((1f - alpha) * gyroIntegratedAngle))
            .coerceIn(0f, 90f)

        previousAlgo2Angle = fusedAngle
        return fusedAngle
    }

    fun reset() {
        previousAlgo1Angle = 0f
        isFirstAlgo1Sample = true
        previousAlgo2Angle = 0f
        isFirstAlgo2Sample = true
    }
}
