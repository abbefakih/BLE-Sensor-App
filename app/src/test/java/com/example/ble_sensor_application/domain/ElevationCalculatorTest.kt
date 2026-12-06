package com.example.ble_sensor_application.domain

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class ElevationCalculatorTest {

    private lateinit var calculator: ElevationCalculator

    @Before
    fun setup() {
        calculator = ElevationCalculator()
    }

    @Test
    fun `test arm resting straight down (0 degrees)`() {
        // Gravity pulling entirely on the Y axis (aligned with arm)
        val ax = 0f
        val ay = 9.8f
        val az = 0f

        val angle = calculator.calculateEwmaAngle(ax, ay, az, alpha = 1.0f)
        assertEquals(0f, angle, 0.1f)
    }

    @Test
    fun `test arm horizontal (90 degrees)`() {
        // Gravity pulling entirely on the Z axis (perpendicular to arm)
        val ax = 0f
        val ay = 0f
        val az = 9.8f

        val angle = calculator.calculateEwmaAngle(ax, ay, az, alpha = 1.0f)
        assertEquals(90f, angle, 0.1f)
    }

    @Test
    fun `test EWMA filter applies smoothing`() {
        // First sample: should be accepted 100% despite alpha
        calculator.calculateEwmaAngle(ax = 0f, ay = 9.8f, az = 0f, alpha = 0.5f) // 0 degrees

        // Second sample: sudden jump to 90 degrees. Alpha is 0.2
        // Output should be (0.2 * 90) + (0.8 * 0) = 18 degrees
        val smoothedAngle = calculator.calculateEwmaAngle(ax = 0f, ay = 0f, az = 9.8f, alpha = 0.2f)
        assertEquals(18f, smoothedAngle, 0.1f)
    }

    @Test
    fun `test Complementary filter integrates gyro and accelerometer`() {
        // Initial state at 0 degrees
        calculator.calculateComplementaryAngle(0f, 9.8f, 0f, 0f, 0f, 0.5f) // dt=0 handles initialization

        // Sudden physical move: Accelerometer reads 90 deg, Gyro reads 90 deg/s for 1 second
        // Accel says 90 deg.
        // Gyro integrated says 0 + (90 * 1.0) = 90 deg.
        // If alpha is 0.5: (0.5 * 90) + (0.5 * 90) = 90 degrees.
        val fusedAngle = calculator.calculateComplementaryAngle(
            ax = 0f, ay = 0f, az = 9.8f,
            gx = 90f, dt = 1.0f, alpha = 0.5f
        )
        assertEquals(90f, fusedAngle, 0.1f)
    }

    @Test
    fun `test Complementary filter handles zero time delta`() {
        val fusedAngle = calculator.calculateComplementaryAngle(
            ax = 0f, ay = 0f, az = 9.8f,
            gx = 500f, dt = 0.0f, alpha = 0.5f
        )
        // With dt=0, it should fallback to pure accelerometer to avoid NaN/Infinity
        assertEquals(90f, fusedAngle, 0.1f)
    }
}
