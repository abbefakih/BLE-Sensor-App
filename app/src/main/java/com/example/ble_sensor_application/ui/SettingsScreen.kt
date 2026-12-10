package com.example.ble_sensor_application.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble_sensor_application.viewmodel.SettingsViewModel

data class NamedPalette(
    val name: String,
    val primary: Color,
    val secondary: Color
)

val NamedThemePalettes = listOf(
    NamedPalette("Forest", Color(0xFF43A047), Color(0xFF81C784)),
    NamedPalette("Lavender", Color(0xFF6650A4), Color(0xFF9575CD)),
    NamedPalette("Crimson", Color(0xFFE53935), Color(0xFFFF8A80)),
    NamedPalette("Ocean", Color(0xFF1E88E5), Color(0xFF64B5F6)),
    NamedPalette("Amber", Color(0xFFFFB300), Color(0xFFFFE082)),
    NamedPalette("Teal", Color(0xFF00ACC1), Color(0xFF4DD0E1))
)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onBack: () -> Unit = {}
) {
    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val showGrid by viewModel.showGrid.collectAsState()
    val selectedColor by viewModel.selectedColor.collectAsState()

    val highContrastSwitchColors = SwitchDefaults.colors(
        checkedThumbColor = Color.White,
        checkedTrackColor = selectedColor,
        checkedBorderColor = MaterialTheme.colorScheme.onSurface,
        uncheckedThumbColor = MaterialTheme.colorScheme.onSurface,
        uncheckedTrackColor = MaterialTheme.colorScheme.surface,
        uncheckedBorderColor = MaterialTheme.colorScheme.onSurface
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
    ) {
        // Top Header with Back Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("← Back", fontWeight = FontWeight.Bold)
                }

                Spacer(modifier = Modifier.width(16.dp))

                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // MARK: - Appearance Section
        item {
            SectionHeader("APPEARANCE")

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Dark Mode Row with Moon/Sun Icon
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically,   modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                        ) {
                            SmallSettingBadge(accentColor = selectedColor) {
                                // Moon / Sun vector symbol
                                drawCircle(
                                    color = selectedColor,
                                    radius = size.minDimension * 0.28f
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isDarkMode) "Dark Mode" else "Light Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Adjust screen brightness for your environment",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Switch(
                            checked = isDarkMode,
                            onCheckedChange = { viewModel.setDarkMode(it) },
                            colors = highContrastSwitchColors
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 14.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    )

                    // Colour Theme Grid (SwiftUI-style gradient pills with borders & checkmarks)
                    Text(
                        text = "Colour theme",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Choose the atmosphere of your app.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // 2-column grid of palette pills
                    NamedThemePalettes.chunked(2).forEach { rowPalettes ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowPalettes.forEach { palette ->
                                val isSelected = palette.primary.value == selectedColor.value
                                val borderColor by animateColorAsState(
                                    targetValue = if (isSelected) palette.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    label = "border"
                                )

                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(13.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(13.dp)
                                        )
                                        .clickable { viewModel.setColor(palette.primary) }
                                        .padding(11.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Gradient circle swatch
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(palette.primary, palette.secondary)
                                                )
                                            )
                                    )

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Text(
                                        text = palette.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (isSelected) {
                                        Text(
                                            text = "✓",
                                            color = palette.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            SectionFooter("Your appearance choices are saved and shared across the app.")
        }
// MARK: - Chart & Visualization Section
        item {
            SectionHeader("VISUALIZATION")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                            .padding(end = 12.dp)
                    ) {
                        SmallSettingBadge(accentColor = selectedColor) {
// Mini 3x3 grid icon drawn in Canvas
                            val step = size.width / 3f
                            for (i in 1..2) {
                                drawLine(selectedColor, Offset(step * i, 0f), Offset(step * i, size.height), strokeWidth = 3f)
                                drawLine(selectedColor, Offset(0f, step * i), Offset(size.width, step * i), strokeWidth = 3f)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Chart Grid Lines",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Display 0°, 45°, and 90° reference lines",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                    }
                    Switch(
                        checked = showGrid,
                        onCheckedChange = { viewModel.setShowGrid(it) },
                        colors = highContrastSwitchColors
                    )
                }
            }
        }
// MARK: - About Section
        item {
            SectionHeader("ABOUT")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SmallSettingBadge(accentColor = selectedColor) {
// Mini pulse/wave icon
                            val path = Path().apply {
                                moveTo(0f, size.height * 0.6f)
                                lineTo(size.width * 0.35f, size.height * 0.6f)
                                lineTo(size.width * 0.5f, size.height * 0.2f)
                                lineTo(size.width * 0.65f, size.height * 0.8f)
                                lineTo(size.width, size.height * 0.4f)
                            }
                            drawPath(path, color = selectedColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Shoulder Elevation Monitor",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Real-time ergonomic angle & IMU sensor tracking.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 12.dp),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f)
                    )
                    Text(
                        text = "Supports internal Android IMU and Polar BLE sensors.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}
@Composable
private fun SmallSettingBadge(
    accentColor: Color,
    onDrawIcon: androidx.compose.ui.graphics.drawscope.DrawScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(accentColor.copy(alpha = 0.15f))
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            onDrawIcon()
        }
    }
}
@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.65f),
        modifier = Modifier.padding(start = 4.dp, bottom = 6.dp)
    )
}
@Composable
private fun SectionFooter(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 4.dp, top = 6.dp)
    )
}