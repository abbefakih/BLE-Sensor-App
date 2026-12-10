package com.example.ble_sensor_application.domain

/**
 * Represents possible errors that can occur during sensor measurement.
 */
sealed class SensorError(message: String? = null) : Exception(message) {
    
    class DisconnectedMidRecording : SensorError("Sensor disconnected unexpectedly while recording.") {
        override fun equals(other: Any?): Boolean = this === other || other is DisconnectedMidRecording
        override fun hashCode(): Int = javaClass.hashCode()
    }

    class BluetoothOff : SensorError("Bluetooth is turned off. Please enable it and try again.") {
        override fun equals(other: Any?): Boolean = this === other || other is BluetoothOff
        override fun hashCode(): Int = javaClass.hashCode()
    }

    class ConnectionTimeout : SensorError("Connection to the sensor timed out.") {
        override fun equals(other: Any?): Boolean = this === other || other is ConnectionTimeout
        override fun hashCode(): Int = javaClass.hashCode()
    }

    class MissingPermissions : SensorError("Missing required Bluetooth or Location permissions.") {
        override fun equals(other: Any?): Boolean = this === other || other is MissingPermissions
        override fun hashCode(): Int = javaClass.hashCode()
    }
    
    data class UnknownError(val reason: String) : SensorError(reason)
}
