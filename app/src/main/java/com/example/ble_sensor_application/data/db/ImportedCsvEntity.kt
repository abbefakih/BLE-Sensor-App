package com.example.ble_sensor_application.data.db


import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.ble_sensor_application.domain.AngleSample

@Entity(tableName = "imported_csv_files")
data class ImportedCsvEntity(
    @PrimaryKey(autoGenerate = true) val importId: Long = 0,
    val fileName: String,
    val importedAtMs: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "imported_csv_samples",
    foreignKeys = [
        ForeignKey(
            entity = ImportedCsvEntity::class,
            parentColumns = ["importId"],
            childColumns = ["importId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["importId"])]
)
data class ImportedCsvSampleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val importId: Long,
    val timestampNs: Long,
    val algo1Angle: Float,
    val algo2Angle: Float,
    val ax: Float = 0f,
    val ay: Float = 0f,
    val az: Float = 0f
) {
    fun toDomain(): AngleSample = AngleSample(
        timestamp = timestampNs,
        algo1Angle = algo1Angle,
        algo2Angle = algo2Angle,
        ax = ax,
        ay = ay,
        az = az
    )
}