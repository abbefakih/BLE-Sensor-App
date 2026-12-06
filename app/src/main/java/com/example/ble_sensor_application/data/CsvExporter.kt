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

    fun exportSessionToCsv(sessionData: List<AngleSample>): Uri? {
        if (sessionData.isEmpty()) return null

        return try {
            val fileName = "ShoulderElevationSession_${System.currentTimeMillis()}.csv"
            val file = File(context.cacheDir, fileName)

            val writer = FileWriter(file)
            // Write CSV Header
            writer.append("timestamp_ns,algo1_angle_deg,algo2_angle_deg\n")

            // Write Rows
            for (sample in sessionData) {
                writer.append("${sample.timestamp},${sample.algo1Angle},${sample.algo2Angle}\n")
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
