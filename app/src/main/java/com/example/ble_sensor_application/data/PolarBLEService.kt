package com.example.ble_sensor_application.data

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import com.example.ble_sensor_application.domain.AngleSample
import com.example.ble_sensor_application.domain.ElevationCalculator
import com.example.ble_sensor_application.domain.SensorError
import com.polar.sdk.api.PolarBleApi
import com.polar.sdk.api.PolarBleApiCallback
import com.polar.sdk.api.PolarBleApiDefaultImpl
import com.polar.sdk.api.model.PolarDeviceInfo
import io.reactivex.rxjava3.android.schedulers.AndroidSchedulers
import io.reactivex.rxjava3.disposables.CompositeDisposable
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.rx3.awaitFirst
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.milliseconds

class PolarBLEService(context: Context) : SensorRepository {

    private val api: PolarBleApi = PolarBleApiDefaultImpl.defaultImplementation(
        context.applicationContext, // Use applicationContext instead of Service context
        setOf(
            PolarBleApi.PolarBleSdkFeature.FEATURE_POLAR_ONLINE_STREAMING,
            PolarBleApi.PolarBleSdkFeature.FEATURE_POLAR_DEVICE_TIME_SETUP
        )
    )


    private val calculator = ElevationCalculator()
    private val compositeDisposable = CompositeDisposable()

    private var connectedDeviceId: String? = null
    private var streamingReadyDeferred: CompletableDeferred<String>? = null

    private val ewmaAlpha = 0.1f
    private val compAlpha = 0.05f

    init {
        api.setApiCallback(object : PolarBleApiCallback() {
            override fun blePowerStateChanged(powered: Boolean) {
                Log.d("PolarBLEService", "Bluetooth powered: $powered")
            }

            override fun deviceConnected(polarDeviceInfo: PolarDeviceInfo) {
                Log.d("PolarBLEService", "Connected to Polar device: ${polarDeviceInfo.deviceId}")
                connectedDeviceId = polarDeviceInfo.deviceId
            }

            override fun deviceConnecting(polarDeviceInfo: PolarDeviceInfo) {
                Log.d("PolarBLEService", "Connecting to Polar device: ${polarDeviceInfo.deviceId}")
            }

            override fun deviceDisconnected(polarDeviceInfo: PolarDeviceInfo) {
                Log.d("PolarBLEService", "Disconnected from Polar device: ${polarDeviceInfo.deviceId}")
                connectedDeviceId = null
                streamingReadyDeferred = null
            }

            override fun bleSdkFeatureReady(
                identifier: String,
                feature: PolarBleApi.PolarBleSdkFeature
            ) {
                Log.d("PolarBLEService", "Feature ready ($feature) for $identifier")
                if (feature == PolarBleApi.PolarBleSdkFeature.FEATURE_POLAR_ONLINE_STREAMING) {
                    streamingReadyDeferred?.complete(identifier)
                }
            }
        })
    }

    override suspend fun connect(identifier: String?) {
        if (identifier != null) {
            connectAndAwait(identifier)
            return
        }

        try {
            Log.d("PolarBLEService", "Scanning for nearby Polar sensors...")
            val deviceInfo = withTimeout(15_000L.milliseconds) {
                api.searchForDevice()
                    .toObservable()
                    .doOnNext { Log.d("PolarBLEService", "Discovered: ${it.name} (${it.deviceId})") }
                    .take(1)
                    .awaitFirst()
            }
            connectAndAwait(deviceInfo.deviceId)
        } catch (e: Exception) {
            Log.e("PolarBLEService", "Scan/connect failed", e)
            throw SensorError.UnknownError("Failed to find or connect to Polar device: ${e.message}")
        }
    }

    private suspend fun connectAndAwait(deviceId: String) {
        if (connectedDeviceId == deviceId && streamingReadyDeferred?.isCompleted == true) return

        val deferred = CompletableDeferred<String>()
        streamingReadyDeferred = deferred

        try {
            api.connectToDevice(deviceId)
            // Wait until GATT discovery completes and FEATURE_POLAR_ONLINE_STREAMING is ready
            withTimeout(15_000L.milliseconds) {
                deferred.await()
            }
        } catch (e: Exception) {
            streamingReadyDeferred = null
            throw SensorError.UnknownError("Connection timeout for $deviceId: ${e.message}")
        }
    }

    override suspend fun disconnect() {
        connectedDeviceId?.let {
            try {
                api.disconnectFromDevice(it)
            } catch (_: Exception) { }
        }
        connectedDeviceId = null
        streamingReadyDeferred = null
        compositeDisposable.clear()
    }



    @SuppressLint("CheckResult")
    override fun startStreaming(): Flow<AngleSample> = callbackFlow {
        val deviceId = connectedDeviceId
        if (deviceId == null) {
            close(SensorError.DisconnectedMidRecording())
            return@callbackFlow
        }

        calculator.reset()

        var latestAx = 0f
        var latestAy = 0f
        var latestAz = 0f
        var previousTimestampNs = 0L

        val disp = api.enableSDKMode(deviceId)
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                {
                    startAccAndGyroStreams(
                        deviceId = deviceId,
                        onAcc = { ax, ay, az ->
                            latestAx = ax
                            latestAy = ay
                            latestAz = az
                        },
                        onGyro = { gx, _, _, timestampNs ->
                            if (previousTimestampNs == 0L) {
                                previousTimestampNs = timestampNs
                                return@startAccAndGyroStreams
                            }

                            val dtSeconds = (timestampNs - previousTimestampNs) / 1_000_000_000.0f
                            previousTimestampNs = timestampNs

                            val algo1 = calculator.calculateEwmaAngle(latestAx, latestAy, latestAz, ewmaAlpha)
                            val algo2 = calculator.calculateComplementaryAngle(latestAx, latestAy, latestAz, gx, dtSeconds, compAlpha)

                            trySend(
                                AngleSample(
                                    timestamp = timestampNs,
                                    algo1Angle = algo1,
                                    algo2Angle = algo2,
                                    ax = latestAx,
                                    ay = latestAy,
                                    az = latestAz
                                )
                            )
                        },
                        onError = { error ->
                            close(SensorError.UnknownError("Stream failed: ${error.message}"))
                        }
                    )
                },
                { error ->
                    close(SensorError.UnknownError("Failed to enable SDK mode: ${error.message}"))
                }
            )
        compositeDisposable.add(disp)

        awaitClose {
            compositeDisposable.clear()
            try {
                api.disableSDKMode(deviceId).subscribe(
                    { Log.d("PolarBLEService", "SDK mode disabled") },
                    { err -> Log.w("PolarBLEService", "Failed to disable SDK mode: ${err.message}") }
                )
            } catch (_: Exception) { }
        }
    }

    private fun startAccAndGyroStreams(
        deviceId: String,
        onAcc: (Float, Float, Float) -> Unit,
        onGyro: (Float, Float, Float, Long) -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val accDisp = api.requestStreamSettings(deviceId, PolarBleApi.PolarDeviceDataType.ACC)
            .flatMapPublisher { settings ->
                api.startAccStreaming(deviceId, settings.maxSettings())
            }
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { polarAccData ->
                    polarAccData.samples.forEach { sample ->
                        onAcc(sample.x.toFloat(), sample.y.toFloat(), sample.z.toFloat())
                    }
                },
                { error -> onError(error) }
            )
        compositeDisposable.add(accDisp)

        val gyroDisp = api.requestStreamSettings(deviceId, PolarBleApi.PolarDeviceDataType.GYRO)
            .flatMapPublisher { settings ->
                api.startGyroStreaming(deviceId, settings.maxSettings())
            }
            .observeOn(AndroidSchedulers.mainThread())
            .subscribe(
                { polarGyroData ->
                    polarGyroData.samples.forEach { sample ->
                        onGyro(sample.x, sample.y, sample.z, sample.timeStamp)
                    }
                },
                { error -> onError(error) }
            )
        compositeDisposable.add(gyroDisp)
    }

    override suspend fun stopStreaming() {
        // Automatically handled by flow awaitClose
    }
}
