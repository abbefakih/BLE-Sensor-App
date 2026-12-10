package com.example.ble_sensor_application.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("app_settings", Context.MODE_PRIVATE)

    companion object {
        private val DEFAULT_GREEN = Color(0xFF43A047)
    }

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _showGrid = MutableStateFlow(prefs.getBoolean("show_grid", true))
    val showGrid: StateFlow<Boolean> = _showGrid.asStateFlow()

    private val _selectedColor = MutableStateFlow(
        Color(prefs.getInt("primary_color_argb", DEFAULT_GREEN.toArgb()))
    )
    val selectedColor: StateFlow<Color> = _selectedColor.asStateFlow()

    fun setDarkMode(isDark: Boolean) {
        _isDarkMode.value = isDark
        prefs.edit { putBoolean("dark_mode", isDark) }
    }

    fun setShowGrid(show: Boolean) {
        _showGrid.value = show
        prefs.edit { putBoolean("show_grid", show) }
    }

    fun setColor(color: Color) {
        _selectedColor.value = color
        prefs.edit { putInt("primary_color_argb", color.toArgb()) }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(application) as T
        }
    }
}
