package com.example.ble_sensor_application.ui

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble_sensor_application.data.CsvExporter
import com.example.ble_sensor_application.data.db.AppDatabase
import com.example.ble_sensor_application.data.db.SessionEntity
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.viewmodel.MeasurementViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(viewModel: MeasurementViewModel) {
    val sessions by viewModel.allSessions.collectAsState()

    var selectedSession by remember { mutableStateOf<SessionEntity?>(null) }

    if (selectedSession == null) {
        // List View
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                "Session History",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            if (sessions.isEmpty()) {
                Text("No recorded sessions found in database.", color = Color.Gray)
            } else {
                LazyColumn {
                    items(sessions) { session ->
                        SessionItem(session = session) {
                            selectedSession = session
                        }
                        HorizontalDivider()
                    }
                }
            }
        }
    } else {
        // Detail View
        SessionDetailScreen(
            session = selectedSession!!,
            onBack = { selectedSession = null }
        )
    }
}

@Composable
fun SessionItem(session: SessionEntity, onClick: () -> Unit) {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    val dateString = sdf.format(Date(session.startTimeMs))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text("Session ID: ${session.sessionId}", fontWeight = FontWeight.Bold)
            Text(dateString, style = MaterialTheme.typography.bodyMedium)
            Text("Source: ${session.sensorSource.name}", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun SessionDetailScreen(session: SessionEntity, onBack: () -> Unit) {
    val context = LocalContext.current
    val database = remember { AppDatabase.getDatabase(context) }
    var samples by remember { mutableStateOf<List<AngleSample>>(emptyList()) }
    val exporter = remember { CsvExporter(context) }

    LaunchedEffect(session.sessionId) {
        val sampleEntities = database.sensorDao().getSamplesForSessionSync(session.sessionId)
        samples = sampleEntities.map { it.toDomain() }
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(onClick = onBack, modifier = Modifier.padding(bottom = 16.dp)) {
            Text("← Back to List")
        }

        Text("Viewing Session ${session.sessionId}", style = MaterialTheme.typography.headlineSmall)

        Spacer(modifier = Modifier.height(16.dp))

        if (samples.isEmpty()) {
            CircularProgressIndicator()
        } else {
            Box(modifier = Modifier.fillMaxWidth().height(300.dp)) {
                LiveChart(data = samples)
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    val uri = exporter.exportSessionToCsv(samples)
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
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Export CSV")
            }
        }
    }
}
