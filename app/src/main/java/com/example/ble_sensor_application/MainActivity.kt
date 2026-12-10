package com.example.ble_sensor_application

import android.content.pm.PackageManager
import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ble_sensor_application.ui.HistoryScreen
import com.example.ble_sensor_application.ui.MeasurementScreen
import com.example.ble_sensor_application.ui.SettingsScreen
import com.example.ble_sensor_application.ui.theme.BLE_Sensor_ApplicationTheme
import com.example.ble_sensor_application.viewmodel.MeasurementViewModel
import com.example.ble_sensor_application.viewmodel.SettingsViewModel

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Request Bluetooth and Location permissions at runtime
        requestBluetoothPermissions()

        // 1. We no longer inject the repository directly. The Service will handle it.
        // We pass the application context to the AndroidViewModel Factory instead.
        val viewModel: MeasurementViewModel by viewModels {
            MeasurementViewModel.Factory(application) 
        }

        // Initialize SettingsViewModel
        val settingsViewModel: SettingsViewModel by viewModels {
            SettingsViewModel.Factory(application)
        }

        setContent {
            val isDarkMode by settingsViewModel.isDarkMode.collectAsState()
            val showGrid by settingsViewModel.showGrid.collectAsState()
            val primaryColor by settingsViewModel.selectedColor.collectAsState()
// Inside setContent { ... } in MainActivity.kt:
            val pendingImport by viewModel.pendingImport.collectAsState()
            val showSaveImportDialog by viewModel.showSaveImportDialog.collectAsState()
            val context = androidx.compose.ui.platform.LocalContext.current

            if (showSaveImportDialog && pendingImport != null) {
                val (fileName, _) = pendingImport!!
                androidx.compose.material3.AlertDialog(
                    onDismissRequest = { viewModel.dismissPendingImport() },
                    title = {
                        Text(
                            text = "Save Imported CSV?",
                            fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                        )
                    },
                    text = {
                        Text("Do you want to save \"$fileName\" to your imported CSV files?")
                    },
                    dismissButton = {
                        androidx.compose.material3.TextButton(
                            onClick = {
                                viewModel.confirmSavePendingImport()
                                android.widget.Toast.makeText(context, "Saved $fileName", android.widget.Toast.LENGTH_SHORT).show()
                            }
                        ) {
                            Text(
                                text = "Yes",
                                color = Color(0xFF388E3C),
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        }
                    },
                    confirmButton = {
                        androidx.compose.material3.TextButton(
                            onClick = { viewModel.dismissPendingImport() }
                        ) {
                            Text(
                                text = "No",
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                            )
                        }
                    }
                )
            }


            BLE_Sensor_ApplicationTheme(
                darkTheme = isDarkMode,
                dynamicColor = false,
                primaryColorOverride = primaryColor
            ) {
                val navController = rememberNavController()
                var selectedItem by remember { mutableIntStateOf(0) }
                val items = listOf("Live Measurement", "History", "Settings")

                val backgroundGradient = if (isDarkMode) {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF001500), Color(0xFF121212)) // Dark theme: almost black with a small ingredient of green -> dark gray
                    )
                } else {
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFE8F5E9), Color(0xFFFAFAFA)) // Light theme: light pastel green -> almost white
                    )
                }

                Box(modifier = Modifier.fillMaxSize().background(backgroundGradient)) {
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent, // Let the gradient show through
                        bottomBar = {
                            NavigationBar(containerColor = Color.Transparent) {
                                items.forEachIndexed { index, item ->
                                    NavigationBarItem(
                                        selected = selectedItem == index,
                                        onClick = {
                                            if (selectedItem == 1 && index != 1 && pendingImport != null) {
                                                viewModel.requestSaveImportPrompt()
                                            }
                                            selectedItem = index
                                            val route = when (index) {
                                                0 -> "live"
                                                1 -> "history"
                                                else -> "settings"
                                            }
                                            navController.navigate(route) {
                                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },

                                        label = { Text(item) },
                                        icon = { }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        NavHost(
                            navController = navController,
                            startDestination = "live",
                            modifier = Modifier.padding(innerPadding)
                        ) {
                            composable("live") {
                                MeasurementScreen(viewModel = viewModel, showGrid = showGrid)
                            }
                            composable("history") {
                                HistoryScreen(viewModel = viewModel, showGrid = showGrid)
                            }
                            composable("settings") {
                                SettingsScreen(
                                    viewModel = settingsViewModel,
                                    onBack = {
                                        if (!navController.popBackStack()) {
                                            navController.navigate("live") {
                                                launchSingleTop = true
                                            }
                                        }
                                        selectedItem = when (navController.currentDestination?.route) {
                                            "history" -> 1
                                            "settings" -> 2
                                            else -> 0
                                        }
                                    }
                                )
                            }

                        }
                    }
                }
            }
        }
    }

    private fun requestBluetoothPermissions() {
        val permissions =
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
            )

        val missingPermissions = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missingPermissions.toTypedArray(), 1)
        }
    }
}