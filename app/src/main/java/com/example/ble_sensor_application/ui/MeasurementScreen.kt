package com.example.ble_sensor_application.ui



import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble_sensor_application.data.CsvExporter
import com.example.ble_sensor_application.domain.SensorSource
import com.example.ble_sensor_application.ui.components.AlgorithmStatPill
import com.example.ble_sensor_application.ui.components.ElevationArcGauge
import com.example.ble_sensor_application.ui.components.LiveChart
import com.example.ble_sensor_application.ui.components.Sensor3DView
import com.example.ble_sensor_application.viewmodel.MeasurementUiState
import com.example.ble_sensor_application.viewmodel.MeasurementViewModel
import kotlinx.coroutines.launch


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeasurementScreen(
    viewModel: MeasurementViewModel,
    modifier: Modifier = Modifier,
    showGrid: Boolean = true
) {
    val uiState by viewModel.uiState.collectAsState()
    val source by viewModel.selectedSource.collectAsState()
    var show3DView by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val exporter = remember { CsvExporter(context) }
    val coroutineScope = rememberCoroutineScope()

    val currentSample = (uiState as? MeasurementUiState.Recording)?.latestSample

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Header Card + Live Pulsing Status Pill
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
            )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Shoulder Elevation",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = if (source == SensorSource.POLAR_BLE) "Polar BLE IMU" else "Internal Phone IMU",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }

                StatusBadge(uiState = uiState)
            }
        }

        // 2. Animated Ergonomic Arc Gauge + Dual Algorithm Readout
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ElevationArcGauge(
                    angle = currentSample?.algo2Angle ?: 0f,
                    isActive = uiState is MeasurementUiState.Recording
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AlgorithmStatPill(
                        label = "Algo 1 (EWMA)",
                        value = currentSample?.algo1Angle,
                        dotColor = Color(0xFFE53935),
                        modifier = Modifier.weight(1f)
                    )
                    AlgorithmStatPill(
                        label = "Algo 2 (Fusion)",
                        value = currentSample?.algo2Angle,
                        dotColor = Color(0xFF1E88E5),
                        modifier = Modifier.weight(1f)
                    )
                }

            }
        }

        // 3. Segmented Pill Toggle for 2D Graph / 3D Sensor
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            SegmentedButton(
                selected = !show3DView,
                onClick = { show3DView = false },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
            ) {
                Text("2D Live Graph", fontWeight = FontWeight.SemiBold)
            }
            SegmentedButton(
                selected = show3DView,
                onClick = { show3DView = true },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
            ) {
                Text("3D Orientation", fontWeight = FontWeight.SemiBold)
            }
        }

        // 4. Visualization Container
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(195.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(10.dp)
        ) {
            when (val state = uiState) {
                is MeasurementUiState.Recording -> {
                    if (show3DView) {
                        Sensor3DView(sample = state.latestSample, source = source)
                    } else {
                        LiveChart(data = state.sessionData, showGrid = showGrid)
                    }
                }
                is MeasurementUiState.Connecting -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Scanning & connecting to sensor...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is MeasurementUiState.Error -> {
                    Text(
                        text = "Error: ${state.error.message ?: state.error}",
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                is MeasurementUiState.Idle -> {
                    Text(
                        text = if (show3DView) "Press Start to view live 3D tilt" else "Press Start to stream elevation graph",
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 5. Controls (Always Orange for Sensor Switch, Green for Start, Red for Stop)
        // (Wider Orange Sensor Selector on Left + Compact Green/Red Start/Stop on Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val isControlsEnabled = uiState !is MeasurementUiState.Recording && uiState !is MeasurementUiState.Connecting

            // Always Orange: Sensor Selector Button with highlighted active option
            Button(
                onClick = { viewModel.toggleSource() },
                enabled = isControlsEnabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFEF6C00), // Always Orange
                    contentColor = Color.White,
                    disabledContainerColor = Color(0xFFEF6C00).copy(alpha = 0.35f),
                    disabledContentColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                modifier = Modifier
                    .weight(1.65f)
                    .height(48.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Sensor:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    // "Polar" pill (marked when POLAR_BLE is active)
                    val isPolar = source == SensorSource.POLAR_BLE
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isPolar) Color.White else Color.Transparent)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Polar",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isPolar) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isPolar) Color(0xFFE65100) else Color.White.copy(alpha = 0.75f)
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // "Internal" pill (marked when INTERNAL is active)
                    val isInternal = source == SensorSource.INTERNAL
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isInternal) Color.White else Color.Transparent)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Internal",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (isInternal) FontWeight.ExtraBold else FontWeight.Medium,
                            color = if (isInternal) Color(0xFFE65100) else Color.White.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            if (uiState is MeasurementUiState.Recording || uiState is MeasurementUiState.Connecting) {
                // Always Red: Compact Stop Button
                Button(
                    onClick = { viewModel.stopRecording() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFD32F2F),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Stop", fontWeight = FontWeight.Bold)
                }
            } else {
                // Always Green: Compact Start Button
                Button(
                    onClick = { viewModel.startRecording() },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF388E3C),
                        contentColor = Color.White
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Start", fontWeight = FontWeight.Bold)
                }
            }
        }


        Spacer(modifier = Modifier.height(12.dp))

        // 6. Export CSV Button
        Button(
            onClick = {
                coroutineScope.launch {
                    val sessionData = viewModel.getLatestSessionData()
                    if (sessionData.isEmpty()) {
                        Toast.makeText(context, "No samples recorded in this session", Toast.LENGTH_SHORT).show()
                        return@launch
                    }
                    val uri = exporter.exportSessionToCsv(sessionData)
                    if (uri != null) {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri("Session CSV", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val chooser = Intent.createChooser(intent, "Share Session Data").apply {
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(chooser)
                    } else {
                        Toast.makeText(context, "Failed to create CSV file", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            enabled = uiState is MeasurementUiState.Idle && (uiState as MeasurementUiState.Idle).hasRecordedData,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF1E88E5),
                contentColor = Color.White,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
            ),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            Text("Export CSV", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun StatusBadge(uiState: MeasurementUiState) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseAlpha"
    )

    val (dotColor, labelText) = when (uiState) {
        is MeasurementUiState.Recording -> Color(0xFFE53935) to "LIVE"
        is MeasurementUiState.Connecting -> Color(0xFFFFB300) to "CONNECTING"
        is MeasurementUiState.Error -> Color(0xFFD32F2F) to "ERROR"
        is MeasurementUiState.Idle -> Color(0xFF43A047) to "READY"
    }

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(dotColor.copy(alpha = 0.15f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(
                    dotColor.copy(
                        alpha = if (uiState is MeasurementUiState.Recording) pulseAlpha else 1f
                    )
                )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = labelText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = dotColor
        )
    }
}

