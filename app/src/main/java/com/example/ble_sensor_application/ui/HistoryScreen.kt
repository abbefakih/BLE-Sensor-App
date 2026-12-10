package com.example.ble_sensor_application.ui

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.example.ble_sensor_application.data.db.ImportedCsvEntity
import com.example.ble_sensor_application.data.db.SessionEntity
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.SensorSource
import com.example.ble_sensor_application.ui.components.PlaybackView
import com.example.ble_sensor_application.viewmodel.MeasurementViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(viewModel: MeasurementViewModel, showGrid: Boolean = true) {
    val sessions by viewModel.allSessions.collectAsState()
    val importedFiles by viewModel.allImportedCsvFiles.collectAsState()
    val pendingImport by viewModel.pendingImport.collectAsState()

    var selectedSession by remember { mutableStateOf<SessionEntity?>(null) }
    var sessionToDelete by remember { mutableStateOf<SessionEntity?>(null) }
    var selectedSavedImport by remember { mutableStateOf<ImportedCsvEntity?>(null) }
    var importToDelete by remember { mutableStateOf<ImportedCsvEntity?>(null) }
    var showClearAllDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val exporter = remember { CsvExporter(context) }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val parsedSamples = exporter.importSessionFromCsv(uri)
            if (!parsedSamples.isNullOrEmpty()) {
                viewModel.setPendingImport(getFileNameFromUri(context, uri), parsedSamples)
            } else {
                Toast.makeText(context, "Failed to parse CSV file", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Confirmation Dialogs
    sessionToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Delete Session?",
            message = "Do you want to delete Session ${target.sessionId}?",
            onConfirm = {
                viewModel.deleteSession(target.sessionId)
                Toast.makeText(context, "Session ${target.sessionId} deleted", Toast.LENGTH_SHORT).show()
                sessionToDelete = null
            },
            onDismiss = { sessionToDelete = null }
        )
    }

    importToDelete?.let { target ->
        ConfirmActionDialog(
            title = "Delete Imported CSV?",
            message = "Do you want to delete \"${target.fileName}\"?",
            onConfirm = {
                viewModel.deleteImportedCsv(target.importId)
                Toast.makeText(context, "Deleted ${target.fileName}", Toast.LENGTH_SHORT).show()
                importToDelete = null
            },
            onDismiss = { importToDelete = null }
        )
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = "Clear All Sessions?",
            message = "Are you sure you want to delete all recorded sessions and imported CSV files?",
            onConfirm = {
                viewModel.clearAllSessions()
                Toast.makeText(context, "All sessions cleared", Toast.LENGTH_SHORT).show()
                showClearAllDialog = false
            },
            onDismiss = { showClearAllDialog = false }
        )
    }

    // Screen Routing (Detail views vs. History List)
    when {
        pendingImport != null -> {
            val (fileName, samples) = pendingImport!!
            SessionPlaybackDetailView(
                title = "Imported: $fileName",
                samples = samples,
                showGrid = showGrid,
                onBack = { viewModel.requestSaveImportPrompt() },
                onPlaybackCompleted = { viewModel.requestSaveImportPrompt() }
            )
        }
        selectedSavedImport != null -> {
            val target = selectedSavedImport!!
            var samples by remember(target.importId) { mutableStateOf<List<AngleSample>>(emptyList()) }
            LaunchedEffect(target.importId) {
                samples = viewModel.getSamplesForImportedCsv(target.importId)
            }
            SessionPlaybackDetailView(
                title = target.fileName,
                samples = samples,
                showGrid = showGrid,
                onBack = { selectedSavedImport = null }
            )
        }
        selectedSession != null -> {
            val target = selectedSession!!
            var samples by remember(target.sessionId) { mutableStateOf<List<AngleSample>>(emptyList()) }
            LaunchedEffect(target.sessionId) {
                samples = viewModel.getSamplesForSession(target.sessionId)
            }
            SessionPlaybackDetailView(
                title = "Viewing Session ${target.sessionId}",
                samples = samples,
                showGrid = showGrid,
                source = target.sensorSource,
                onBack = { selectedSession = null },
                onExportCsv = { shareCsv(context, exporter, samples) }
            )
        }
        else -> {
            HistoryListContent(
                sessions = sessions,
                importedFiles = importedFiles,
                onSelectSession = { selectedSession = it },
                onLongPressSession = { sessionToDelete = it },
                onSelectImport = { selectedSavedImport = it },
                onLongPressImport = { importToDelete = it },
                onImportClick = { csvLauncher.launch("*/*") },
                onClearAllClick = { showClearAllDialog = true }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryListContent(
    sessions: List<SessionEntity>,
    importedFiles: List<ImportedCsvEntity>,
    onSelectSession: (SessionEntity) -> Unit,
    onLongPressSession: (SessionEntity) -> Unit,
    onSelectImport: (ImportedCsvEntity) -> Unit,
    onLongPressImport: (ImportedCsvEntity) -> Unit,
    onImportClick: () -> Unit,
    onClearAllClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Session History", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                Text("Tap to view • Long-press an item to delete", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
            }
        }

        if (sessions.isEmpty() && importedFiles.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No recorded sessions found in database.", color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.75f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(sessions, key = { "session_${it.sessionId}" }) { session ->
                    val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(session.startTimeMs))
                    HistoryListCard(
                        title = "Session ID: ${session.sessionId}",
                        subtitle = "$date • ${session.sensorSource.name}",
                        actionLabel = "View →",
                        onClick = { onSelectSession(session) },
                        onLongClick = { onLongPressSession(session) }
                    )
                }

                if (importedFiles.isNotEmpty()) {
                    item {
                        Text(
                            text = "Imported CSV Files",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                        )
                    }
                    items(importedFiles, key = { "import_${it.importId}" }) { file ->
                        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date(file.importedAtMs))
                        HistoryListCard(
                            title = file.fileName,
                            subtitle = "Imported: $date",
                            actionLabel = "Open →",onClick = { onSelectImport(file) },
                            onLongClick = { onLongPressImport(file) }
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = onImportClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5), contentColor = Color.White),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Import CSV", fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onClearAllClick,
                enabled = sessions.isNotEmpty() || importedFiles.isNotEmpty(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD32F2F),
                    contentColor = Color.White,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Text("Clear all sessions", fontWeight = FontWeight.Bold)
            }
        }
    }
}
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HistoryListCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f))
            }
            Text(actionLabel, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}
@Composable
private fun SessionPlaybackDetailView(
    title: String,
    samples: List<AngleSample>,
    showGrid: Boolean,
    source: SensorSource = SensorSource.POLAR_BLE,
    onBack: () -> Unit,
    onPlaybackCompleted: (() -> Unit)? = null,
    onExportCsv: (() -> Unit)? = null
) {
    var show3DView by remember { mutableStateOf(false) }
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Button(
            onClick = onBack,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ),
            modifier = Modifier.padding(bottom = 12.dp)
        ) {
            Text("← Back to List", fontWeight = FontWeight.Bold)
        }
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f))
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(16.dp)
            )
        }
        if (samples.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                SegmentedButton(
                    selected = !show3DView,
                    onClick = { show3DView = false },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("2D Graph", fontWeight = FontWeight.SemiBold) }
                SegmentedButton(
                    selected = show3DView,
                    onClick = { show3DView = true },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("3D Sensor", fontWeight = FontWeight.SemiBold) }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
                    .padding(8.dp)
            ) {
                PlaybackView(
                    samples = samples,
                    show3DView = show3DView,
                    grid = showGrid,
                    source = source,
                    onPlaybackCompleted = onPlaybackCompleted
                )
            }
            if (onExportCsv != null) {
                Spacer(modifier = Modifier.weight(1f))
                Button(
                    onClick = onExportCsv,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5), contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
                ) {
                    Text("Export CSV", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
@Composable
private fun ConfirmActionDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        dismissButton = {
            TextButton(onClick = onConfirm) {
                Text("Yes", color = Color(0xFFD32F2F), fontWeight = FontWeight.Bold)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("No", fontWeight = FontWeight.Bold)
            }
        }
    )
}
private fun shareCsv(context: Context, exporter: CsvExporter, samples: List<AngleSample>) {
    val uri = exporter.exportSessionToCsv(samples)
    if (uri != null) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri("Session CSV", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Session Data").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        })
    } else {
        Toast.makeText(context, "Failed to create CSV file", Toast.LENGTH_SHORT).show()
    }
}
private fun getFileNameFromUri(context: Context, uri: Uri): String {
    var name: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (nameIndex != -1 && cursor.moveToFirst()) name = cursor.getString(nameIndex)
        }
    }
    return name ?: uri.lastPathSegment ?: "Imported_${System.currentTimeMillis()}.csv"
}
