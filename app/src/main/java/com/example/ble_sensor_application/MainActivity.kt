package com.example.ble_sensor_application

import android.content.pm.PackageManager
import android.os.Build
import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.app.ActivityCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController



import com.example.ble_sensor_application.ui.HistoryScreen
import com.example.ble_sensor_application.ui.MeasurementScreen
import com.example.ble_sensor_application.ui.theme.BLE_Sensor_ApplicationTheme
import com.example.ble_sensor_application.viewmodel.MeasurementViewModel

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

        setContent {
            BLE_Sensor_ApplicationTheme {
                val navController = rememberNavController()
                var selectedItem by remember { mutableIntStateOf(0) }
                val items = listOf("Live Measurement", "History")

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        NavigationBar {
                            items.forEachIndexed { index, item ->
                                NavigationBarItem(
                                    selected = selectedItem == index,
                                    onClick = {
                                        selectedItem = index
                                        navController.navigate(if (index == 0) "live" else "history") {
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
                            MeasurementScreen(viewModel = viewModel)
                        }
                        composable("history") {
                            HistoryScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    private fun requestBluetoothPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(
                Manifest.permission.BLUETOOTH_SCAN,
                Manifest.permission.BLUETOOTH_CONNECT,
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.POST_NOTIFICATIONS
            )
        } else {
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        }

        val missingPermissions = permissions.filter {
            checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }

        if (missingPermissions.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missingPermissions.toTypedArray(), 1)
        }
    }
}