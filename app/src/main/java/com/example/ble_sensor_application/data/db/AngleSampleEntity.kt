package com.example.ble_sensor_application.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ble_sensor_application.domain.AngleSample

@Entity(
    tableName = "angle_samples",
    foreignKeys = [
        ForeignKey(
            entity = SessionEntity::class,
            parentColumns = ["sessionId"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["sessionId"])]
)
data class AngleSampleEntity(
    @PrimaryKey(autoGenerate = true) val sampleId: Long = 0,
    val sessionId: Long,
    val timestampNs: Long,
    val algo1Angle: Float,
    val algo2Angle: Float,
    val ax: Float = 0f,
    val ay: Float = 0f,
    val az: Float = 0f
) {
    fun toDomain(): AngleSample {
        return AngleSample(
            timestamp = timestampNs,
            algo1Angle = algo1Angle,
            algo2Angle = algo2Angle,
            ax = ax,
            ay = ay,
            az = az
        )
    }
}
