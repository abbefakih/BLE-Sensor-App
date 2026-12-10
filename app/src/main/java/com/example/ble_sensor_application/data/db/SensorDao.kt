package com.example.ble_sensor_application.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SensorDao {

    @Insert
    suspend fun insertSession(session: SessionEntity): Long

    @Insert
    suspend fun insertSample(sample: AngleSampleEntity): Long

    @Query("SELECT * FROM sessions ORDER BY startTimeMs DESC")
    fun getAllSessions(): Flow<List<SessionEntity>>

    @Query("SELECT * FROM angle_samples WHERE sessionId = :sessionId ORDER BY timestampNs ASC")
    fun getSamplesForSession(sessionId: Long): Flow<List<AngleSampleEntity>>

    @Query("SELECT * FROM angle_samples WHERE sessionId = :sessionId ORDER BY timestampNs ASC")
    suspend fun getSamplesForSessionSync(sessionId: Long): List<AngleSampleEntity>

    @Query("DELETE FROM angle_samples WHERE sessionId = :sessionId")
    suspend fun deleteSamplesForSession(sessionId: Long): Int

    @Query("DELETE FROM sessions WHERE sessionId = :sessionId")
    suspend fun deleteSession(sessionId: Long): Int

    @Query("DELETE FROM angle_samples")
    suspend fun deleteAllSamples(): Int

    @Query("DELETE FROM sessions")
    suspend fun deleteAllSessions(): Int

    // --- Imported CSV Files ---
    @Insert
    suspend fun insertImportedCsv(csv: ImportedCsvEntity): Long

    @Insert
    suspend fun insertImportedCsvSamples(samples: List<ImportedCsvSampleEntity>): List<Long>

    @Query("SELECT * FROM imported_csv_files ORDER BY importedAtMs DESC")
    fun getAllImportedCsvFiles(): Flow<List<ImportedCsvEntity>>

    @Query("SELECT * FROM imported_csv_samples WHERE importId = :importId ORDER BY timestampNs ASC")
    suspend fun getSamplesForImportedCsvSync(importId: Long): List<ImportedCsvSampleEntity>

    @Query("DELETE FROM imported_csv_files WHERE importId = :importId")
    suspend fun deleteImportedCsv(importId: Long): Int

    @Query("DELETE FROM imported_csv_files")
    suspend fun deleteAllImportedCsvFiles(): Int

}
