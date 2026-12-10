package com.example.ble_sensor_application.data

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.ble_sensor_application.domain.AngleSample
import java.io.File
import java.io.FileWriter

/**
 * Handles formatting AngleSample data into a CSV and saving it to the device cache.
 */
class CsvExporter(private val context: Context) {

    fun importSessionFromCsv(uri: Uri): List<AngleSample>? {
        return try {
            val samples = mutableListOf<AngleSample>()
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.useLines { lines ->
                // Skip the header line
                lines.drop(1).forEach { line ->
                    val parts = line.split(",")
                    if (parts.size >= 3) {
                        val timestamp = parts[0].toLongOrNull() ?: 0L
                        val algo1 = parts[1].toFloatOrNull() ?: 0f
                        val algo2 = parts[2].toFloatOrNull() ?: 0f
                        samples.add(AngleSample(timestamp, algo1, algo2))
                    }
                }
            }
            samples.ifEmpty { null }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun exportSessionToCsv(sessionData: List<AngleSample>): Uri? {
        if (sessionData.isEmpty()) return null

        return try {
            val fileName = "ShoulderElevationSession_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)

            val writer = FileWriter(file)
            // Write CSV Header
            writer.append("timestamp_ns,algo1_angle_deg,algo2_angle_deg\n")

            // Write Rows
            for ((timestamp, algo1Angle, algo2Angle) in sessionData) {
                writer.append("$timestamp,$algo1Angle,$algo2Angle\n")
            }

            writer.flush()
            writer.close()

            // Return a FileProvider URI to share it securely
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
