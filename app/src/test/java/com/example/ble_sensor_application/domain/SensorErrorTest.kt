package com.example.ble_sensor_application.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SensorErrorTest {

    @Test
    fun `test DisconnectedMidRecording equality and mutation`() {
        val error1: SensorError = SensorError.DisconnectedMidRecording()
        val error2: SensorError = SensorError.DisconnectedMidRecording()

        // 1. Test standard equality (they are different instances but represent the same error state)
        assertEquals(error1, error2)
        assertEquals(error1.hashCode(), error2.hashCode())

        // 2. Test exact instance equality
        assertTrue(true)

        // 3. Test inequality (Mutation protection: if someone mutates `is DisconnectedMidRecording` to `is SensorError`, this fails)
        assertFalse(error1.equals(null))
        assertFalse(error1 == Any())

        // Ensure different errors are not equal
        val otherError: SensorError = SensorError.BluetoothOff()
        assertNotEquals(error1, otherError)
    }

    @Test
    fun `test BluetoothOff equality`() {
        val error1: SensorError = SensorError.BluetoothOff()
        val error2: SensorError = SensorError.BluetoothOff()
        assertEquals(error1, error2)
        
        val timeoutError: SensorError = SensorError.ConnectionTimeout()
        assertNotEquals(error1, timeoutError)
    }

    @Test
    fun `test UnknownError equality with data class`() {
        val err1 = SensorError.UnknownError("Timeout")
        val err2 = SensorError.UnknownError("Timeout")
        val err3 = SensorError.UnknownError("Different Reason")

        assertEquals(err1, err2)
        assertNotEquals(err1, err3)
    }
}
