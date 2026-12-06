package com.example.ble_sensor_application.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface SensorDao {

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Insert
    suspend fun insertSamples(samples: List<AngleSampleEntity>)

    @Insert
    suspend fun insertSample(sample: AngleSampleEntity)

    @Query("SELECT * FROM sessions ORDER BY startTimeMs DESC")
    fun getAllSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM angle_samples WHERE sessionId = :sessionId ORDER BY timestampNs ASC")
    fun getSamplesForSession(sessionId: Long): Flow<List<AngleSampleEntity>>

    @Query("SELECT * FROM angle_samples WHERE sessionId = :sessionId ORDER BY timestampNs ASC")
    suspend fun getSamplesForSessionSync(sessionId: Long): List<AngleSampleEntity>

    @Query("DELETE FROM sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: Long)
}
