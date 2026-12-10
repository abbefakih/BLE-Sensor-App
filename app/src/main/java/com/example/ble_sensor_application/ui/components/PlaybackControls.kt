package com.example.ble_sensor_application.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.SensorSource

import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds



    @Composable
    fun PlaybackView(
        samples: List<AngleSample>,
        show3DView: Boolean,
        grid: Boolean,
        source: SensorSource = SensorSource.POLAR_BLE,
        onPlaybackCompleted: (() -> Unit)? = null
    ) {
        var playbackIndex by remember { mutableIntStateOf(0) }
        var isPlaying by remember { mutableStateOf(true) }
        LaunchedEffect(isPlaying, samples) {
            if (isPlaying && samples.isNotEmpty()) {
                while (playbackIndex < samples.size - 1) {
                    delay(20.milliseconds)
                    playbackIndex++
                }
                isPlaying = false
                onPlaybackCompleted?.invoke()
            }
        }
        val currentSample = if (samples.isNotEmpty()) samples[playbackIndex] else null
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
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
            Box(modifier = Modifier.weight(1f)) {
                if (show3DView) {
                    if (currentSample != null) {
                        Sensor3DView(sample = currentSample, source = source)
                    }
                } else {
                    LiveChart(data = samples, playbackIndex = playbackIndex, showGrid = grid)
                }
            }
            Slider(
                value = playbackIndex.toFloat(),
                onValueChange = {
                    isPlaying = false
                    playbackIndex = it.toInt()
                },
                valueRange = 0f..(maxOf(1, samples.size - 1).toFloat()),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
            )
            val currentElapsedTime = if (samples.isNotEmpty()) {
                val startNs = samples.first().timestamp
                val currentNs = samples[playbackIndex].timestamp
                (currentNs - startNs) / 1_000_000_000f
            } else 0f
            val totalElapsedTime = if (samples.isNotEmpty()) {
                val startNs = samples.first().timestamp
                val endNs = samples.last().timestamp
                (endNs - startNs) / 1_000_000_000f
            } else 0f
            Text(
                text = "Time: ${"%.1f".format(currentElapsedTime)}s / ${"%.1f".format(totalElapsedTime)}s",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(bottom = 4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ScrubButton(
                    label = "<<",
                    direction = -1,
                    samplesSize = samples.size,
                    onScrub = { delta ->
                        isPlaying = false
                        playbackIndex = (playbackIndex + delta).coerceIn(0, maxOf(0, samples.size - 1))
                    }
                )
                Button(onClick = {
                    if (playbackIndex >= samples.size - 1) playbackIndex = 0
                    isPlaying = !isPlaying
                }) {
                    Text(if (isPlaying) "Pause" else "Play", fontWeight = FontWeight.Bold)
                }
                ScrubButton(
                    label = ">>",
                    direction = 1,
                    samplesSize = samples.size,
                    onScrub = { delta ->
                        isPlaying = false
                        playbackIndex = (playbackIndex + delta).coerceIn(0, maxOf(0, samples.size - 1))
                    }
                )
            }
            Text(
                text = "${playbackIndex + 1} / ${samples.size}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(top = 4.dp)
            )
        }
    }
    @Composable
    private fun ScrubButton(
        label: String,
        direction: Int,
        samplesSize: Int,
        onScrub: (Int) -> Unit
    ) {
        val coroutineScope = rememberCoroutineScope()
        val currentOnScrub by rememberUpdatedState(onScrub)
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.pointerInput(samplesSize) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    currentOnScrub(direction * 5)
                    var holdTime = 0L
                    val job = coroutineScope.launch {
                        delay(150.milliseconds)
                        while (true) {
                            val step = when {
                                holdTime > 1500 -> 40
                                holdTime > 600 -> 15
                                else -> 5
                            }
                            currentOnScrub(direction * step)
                            delay(30.milliseconds)
                            holdTime += 30
                        }
                    }
                    waitForUpOrCancellation()
                    job.cancel()
                }
            }
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(label, fontWeight = FontWeight.Bold)
            }
        }
    }
