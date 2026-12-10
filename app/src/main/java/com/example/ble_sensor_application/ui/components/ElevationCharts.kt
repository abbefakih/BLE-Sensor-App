package com.example.ble_sensor_application.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.SensorSource
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin




    @Composable
    fun LiveChart(data: List<AngleSample>, playbackIndex: Int? = null, showGrid: Boolean = true) {
        if (data.isEmpty()) return

        val firstTimestamp = data.first().timestamp
        val lastTimestamp = data.last().timestamp
        val elapsedSeconds = (lastTimestamp - firstTimestamp) / 1_000_000_000f

        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(end = 6.dp, top = 2.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {

                    Text("90°", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("45°", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                    Text("0°", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val paddingPx = 8.dp.toPx()
                        val width = size.width
                        val drawableHeight = size.height - (paddingPx * 2)
                        val y0Deg = size.height - paddingPx
                        val y45Deg = paddingPx + drawableHeight / 2f
                        if (showGrid) {
                            drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, y0Deg), Offset(width, y0Deg), strokeWidth = 2f)
                            drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, y45Deg), Offset(width, y45Deg), strokeWidth = 2f)
                            drawLine(Color.Gray.copy(alpha = 0.35f), Offset(0f, paddingPx), Offset(width, paddingPx), strokeWidth = 2f)
                            for (i in 1..4) {
                                val xLine = width * (i / 5f)
                                drawLine(Color.Gray.copy(alpha = 0.2f), Offset(xLine, 0f), Offset(xLine, size.height), strokeWidth = 2f)
                            }
                        }
                        val maxVisiblePoints = 200
                        val xStep = width / (maxVisiblePoints.coerceAtLeast(2).toFloat() - 1)
                        val algo1Path = Path()
                        val algo2Path = Path()
                        val algo2FillPath = Path()
                        val currentIndex = playbackIndex ?: (data.size - 1)
                        val startIndex = maxOf(0, currentIndex - maxVisiblePoints + 1)
                        val emptyPointsOffset = maxOf(0, maxVisiblePoints - (currentIndex - startIndex + 1))
                        val pointsToDraw = data.subList(startIndex, currentIndex + 1)
                        if (pointsToDraw.isEmpty()) return@Canvas
                        var firstX = 0f
                        var lastX = 0f
                        var lastY2 = y0Deg
                        pointsToDraw.forEachIndexed { index, sample ->
                            val x = (emptyPointsOffset + index) * xStep
                            val y1 = y0Deg - (sample.algo1Angle / 90f * drawableHeight)
                            val y2 = y0Deg - (sample.algo2Angle / 90f * drawableHeight)
                            if (index == 0) {
                                firstX = x
                                algo1Path.moveTo(x, y1)
                                algo2Path.moveTo(x, y2)
                                algo2FillPath.moveTo(x, y0Deg)
                                algo2FillPath.lineTo(x, y2)
                            } else {
                                algo1Path.lineTo(x, y1)
                                algo2Path.lineTo(x, y2)
                                algo2FillPath.lineTo(x, y2)
                            }
                            lastX = x
                            lastY2 = y2
                        }
                        algo2FillPath.lineTo(lastX, y0Deg)
                        algo2FillPath.lineTo(firstX, y0Deg)
                        algo2FillPath.close()
                        drawPath(
                            path = algo2FillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF1E88E5).copy(alpha = 0.28f),
                                    Color(0xFF1E88E5).copy(alpha = 0.0f)
                                )
                            )
                        )
                        drawPath(
                            path = algo1Path,
                            color = Color(0xFFE53935),
                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawPath(
                            path = algo2Path,
                            color = Color(0xFF1E88E5),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawCircle(
                            color = Color(0xFF1E88E5).copy(alpha = 0.3f),
                            radius = 8.dp.toPx(),
                            center = Offset(lastX, lastY2)
                        )
                        drawCircle(
                            color = Color(0xFF1E88E5),
                            radius = 4.dp.toPx(),
                            center = Offset(lastX, lastY2)
                        )
                    }
                }
            }
            Text(
                text = "Elapsed time: ${"%.1f".format(elapsedSeconds)}s",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Gray,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp)
            )
        }
    }
    @Composable
    fun Sensor3DView(
        sample: AngleSample,
        source: SensorSource = SensorSource.POLAR_BLE
    ) {
        val pitch = (-sample.algo2Angle).coerceIn(-75f, 0f)
        val rawRollRad = atan2(sample.ax.toDouble(), sample.az.toDouble())
        val roll = Math.toDegrees(rawRollRad).toFloat()

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val maxRadius = size.minDimension * 0.44f

                drawCircle(
                    color = Color.Gray.copy(alpha = 0.25f),
                    radius = maxRadius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color.Gray.copy(alpha = 0.18f),
                    radius = maxRadius * 0.6f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
                drawLine(
                    color = Color.Gray.copy(alpha = 0.2f),
                    start = Offset(center.x - maxRadius, center.y),
                    end = Offset(center.x + maxRadius, center.y),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = Color.Gray.copy(alpha = 0.2f),
                    start = Offset(center.x, center.y - maxRadius),
                    end = Offset(center.x, center.y + maxRadius),
                    strokeWidth = 1.dp.toPx()
                )
            }

            Card(
                modifier = Modifier
                    .size(95.dp, 145.dp)
                    .graphicsLayer {
                        rotationX = pitch
                        rotationZ = roll
                        cameraDistance = 12f * density
                    },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE53935)),
                elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFEF5350), Color(0xFFC62828))
                            )
                        )
                        .padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("▲ TOP", color = Color.White, style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = if (source == SensorSource.POLAR_BLE) "POLAR" else "IMU",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${"%.0f".format(sample.algo2Angle)}°",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
            }
        }
    }



    @Composable
    fun ElevationArcGauge(angle: Float, isActive: Boolean) {
        val animatedAngle by animateFloatAsState(
            targetValue = angle.coerceIn(0f, 90f),
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 300f),
            label = "gaugeAngle"
        )

        val targetZoneColor = when {
            animatedAngle < 45f -> Color(0xFF43A047)
            animatedAngle < 70f -> Color(0xFFFFB300)
            else -> Color(0xFFE53935)
        }
        val zoneColor by animateColorAsState(targetValue = targetZoneColor, label = "zoneColor")

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Canvas(modifier = Modifier.size(210.dp, 115.dp)) {
                val strokeWidth = 14.dp.toPx()
                val arcDiameter = size.width - strokeWidth
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)
                val arcSize = Size(arcDiameter, arcDiameter)

                drawArc(
                    color = Color.Gray.copy(alpha = 0.2f),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val sweep = (animatedAngle / 90f) * 180f
                drawArc(
                    color = if (isActive) zoneColor else Color.Gray.copy(alpha = 0.4f),
                    startAngle = 180f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                val rad = Math.toRadians(180.0 + sweep)
                val radius = arcDiameter / 2f
                val center = Offset(size.width / 2f, strokeWidth / 2f + radius)
                val tipX = center.x + (radius * cos(rad)).toFloat()
                val tipY = center.y + (radius * sin(rad)).toFloat()

                drawCircle(
                    color = Color.White,
                    radius = 5.dp.toPx(),
                    center = Offset(tipX, tipY)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 4.dp)
            ) {
                Text(
                    text = "${"%.1f".format(animatedAngle)}°",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isActive) zoneColor else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = when {
                        !isActive -> "Ergonomic Zone"
                        animatedAngle < 45f -> "Low Strain (0°–45°)"
                        animatedAngle < 70f -> "Moderate Strain (45°–70°)"
                        else -> "High Strain (>70°)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }

    @Composable
    fun AlgorithmStatPill(
        label: String,
        value: Float?,
        dotColor: Color,
        modifier: Modifier = Modifier
    ) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (value != null) "${"%.1f".format(value)}°" else "--",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }


