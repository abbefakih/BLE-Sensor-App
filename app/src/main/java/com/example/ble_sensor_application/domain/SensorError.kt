package com.example.ble_sensor_application.domain

/**
 * Represents possible errors that can occur during sensor measurement.
 */
sealed class SensorError : Exception() {
    object BluetoothOff : SensorError()
    object ConnectionTimeout : SensorError()
    object DisconnectedMidRecording : SensorError()
    object MissingPermissions : SensorError()
    data class UnknownError(val reason: String) : SensorError()
}
