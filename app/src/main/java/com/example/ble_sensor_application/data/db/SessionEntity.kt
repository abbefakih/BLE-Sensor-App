package com.example.ble_sensor_application.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.ble_sensor_application.domain.SensorSource

@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true)
    val sessionId: Long = 0,
    val startTimeMs: Long = System.currentTimeMillis(),
    val sensorSource: SensorSource
)
