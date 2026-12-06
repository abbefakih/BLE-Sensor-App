package com.example.ble_sensor_application.ui

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble_sensor_application.data.CsvExporter
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.SensorSource
import com.example.ble_sensor_application.viewmodel.MeasurementUiState
import com.example.ble_sensor_application.viewmodel.MeasurementViewModel
import kotlin.math.atan2
import kotlinx.coroutines.launch

@Composable
fun MeasurementScreen(
    viewModel: MeasurementViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val source by viewModel.selectedSource.collectAsState()
    var show3DView by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exporter = remember { CsvExporter(context) }
    val coroutineScope = rememberCoroutineScope()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Shoulder Elevation Monitor",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // 1. Status and Current Angle Display
        when (val state = uiState) {
            is MeasurementUiState.Idle -> {
                Text("Ready to Record", color = Color.Gray)
                if (state.hasRecordedData) {
                    Text("Session data available in memory.", color = Color.Green)
                }
            }
            is MeasurementUiState.Connecting -> {
                CircularProgressIndicator()
                Text("Connecting to sensor...")
            }
            is MeasurementUiState.Recording -> {
                Text(
                    text = "Algo 1 (EWMA): ${"%.1f".format(state.latestSample.algo1Angle)}°",
                    color = Color.Red,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Algo 2 (Complementary): ${"%.1f".format(state.latestSample.algo2Angle)}°",
                    color = Color.Blue,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            is MeasurementUiState.Error -> {
                Text("Error: ${state.error}", color = Color.Red)
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Toggle Switch for Graph / 3D View
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("2D Graph", style = MaterialTheme.typography.bodySmall)
            Switch(
                checked = show3DView,
                onCheckedChange = { show3DView = it },
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            Text("3D Sensor", style = MaterialTheme.typography.bodySmall)
        }

        // 2. Live Charting / 3D area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .background(Color(0xFFEEEEEE))
                .padding(8.dp)
        ) {
            if (uiState is MeasurementUiState.Recording) {
                val state = uiState as MeasurementUiState.Recording
                if (show3DView) {
                    Sensor3DView(sample = state.latestSample)
                } else {
                    LiveChart(data = state.sessionData)
                }
            } else {
                Text(
                    text = if (show3DView) "3D View Area" else "Chart Area",
                    modifier = Modifier.align(Alignment.Center),
                    color = Color.LightGray
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 3. Controls (Start/Stop/Export/Toggle Source)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Button(
                onClick = { viewModel.toggleSource() },
                enabled = uiState !is MeasurementUiState.Recording
            ) {
                Text(if (source == SensorSource.INTERNAL) "Use: Internal" else "Use: Polar BLE")
            }

            if (uiState is MeasurementUiState.Recording || uiState is MeasurementUiState.Connecting) {
                Button(
                    onClick = { viewModel.stopRecording() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red)
                ) {
                    Text("Stop")
                }
            } else {
                Button(
                    onClick = { viewModel.startRecording() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Start")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Export Button (Only active when Idle and data exists)
        Button(
            onClick = {
                coroutineScope.launch {
                    val sessionData = viewModel.getLatestSessionData()
                    if (sessionData.isEmpty()) {
                        android.widget.Toast.makeText(context, "No samples recorded in this session", android.widget.Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val uri = exporter.exportSessionToCsv(sessionData)
                    if (uri != null) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = android.content.ClipData.newRawUri("Session CSV", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(intent, "Share Session Data").apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(chooser)
                    } else {
                        android.widget.Toast.makeText(context, "Failed to create CSV file", android.widget.Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = uiState is MeasurementUiState.Idle && (uiState as MeasurementUiState.Idle).hasRecordedData,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Export CSV")
        }

    }
}

/**
 * Draws the Arm Elevation Angle over time without relying on 3rd-party charting libraries.
 */
@Composable
fun LiveChart(data: List<AngleSample>) {
    if (data.isEmpty()) return

    Canvas(modifier = Modifier.fillMaxSize()) {
        val paddingPx = 8.dp.toPx()
        val width = size.width
        val drawableHeight = size.height - (paddingPx * 2)

        // Draw guidelines for 0, 45, and 90 degrees inside padded bounds
        val y0Deg = size.height - paddingPx
        val y45Deg = paddingPx + drawableHeight / 2f
        val y90Deg = paddingPx

        drawLine(Color.LightGray, Offset(0f, y0Deg), Offset(width, y0Deg))
        drawLine(Color.LightGray, Offset(0f, y45Deg), Offset(width, y45Deg))
        drawLine(Color.LightGray, Offset(0f, y90Deg), Offset(width, y90Deg))

        val visiblePoints = data.takeLast(200)
        val xStep = width / (visiblePoints.size.coerceAtLeast(2).toFloat() - 1)

        val algo1Path = Path()
        val algo2Path = Path()

        visiblePoints.forEachIndexed { index, sample ->
            val x = index * xStep
            val y1 = y0Deg - (sample.algo1Angle / 90f * drawableHeight)
            val y2 = y0Deg - (sample.algo2Angle / 90f * drawableHeight)

            if (index == 0) {
                algo1Path.moveTo(x, y1)
                algo2Path.moveTo(x, y2)
            } else {
                algo1Path.lineTo(x, y1)
                algo2Path.lineTo(x, y2)
            }
        }

        drawPath(
            path = algo1Path,
            color = Color.Red,
            style = Stroke(width = 3.dp.toPx())
        )

        drawPath(
            path = algo2Path,
            color = Color.Blue,
            style = Stroke(width = 3.dp.toPx())
        )
    }
}

/**
 * Renders a simple 3D Box that mimics the physical sensor's rotation based on accelerometer data.
 */
@Composable
fun Sensor3DView(sample: AngleSample) {
    // Cap pitch at -75f so the card never becomes completely edge-on (invisible) at 90°
    val pitch = (-sample.algo2Angle).coerceIn(-75f, 0f)

    // Roll from accelerometer X and Z (or Y and Z depending on mounting)
    val rawRollRad = atan2(sample.ax.toDouble(), sample.az.toDouble())
    val roll = Math.toDegrees(rawRollRad).toFloat()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .size(120.dp, 200.dp)
                .graphicsLayer {
                    rotationX = pitch
                    rotationZ = roll
                    cameraDistance = 12f * density
                },
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE53935)),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("▲ TOP", color = Color.White, style = MaterialTheme.typography.labelSmall)
                Text("SENSOR", color = Color.White, fontWeight = FontWeight.Bold)
                Text("${"%.0f".format(sample.algo2Angle)}°", color = Color.White)
            }
        }
    }
}
