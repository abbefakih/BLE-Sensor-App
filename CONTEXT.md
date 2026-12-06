# CONTEXT.md — Course & Technical Constraints (HI1033 / CM2023 Lab B:3)

## 1. Course & Submission Constraints
* **Course:** HI1033 / CM2023 (Mobile & Sensor Programming)
* **Strict Language Rule:** All code, comments, UI text, and `.md` files must be written in **English** (do not switch to Swedish even if prompted in Swedish).
* **Platform & Library Policy:**
  * Target platform is strictly **Android (Kotlin + Jetpack Compose)**.
  * Use native Android SDKs (`SensorManager` for internal IMU, `Canvas` for live charts) plus the official **Polar BLE SDK** (Kotlin Coroutines/`Flow` version) for Option A.
  * Do **NOT** import unnecessary third-party UI, charting, or reactive libraries (no RxJava, Retrofit, or third-party chart packages).
  * **No GitHub/Web Access:** You cannot browse GitHub. Use only the exact Polar BLE SDK method signatures listed below—do not invent callbacks or guess older RxJava (`Single`/`Observable`) APIs.
* **Testing Environment:** Unit tests and app verification must run on a **physical device** or **official Xcode Simulator / Android Emulator** (web/browser previews are invalid for grading).

## Polar BLE SDK Method Signatures (Kotlin Coroutines / Flow)
Use these exact signatures from `PolarBleApi` when implementing `PolarBLEService.kt`:

```kotlin
// 1. Device discovery & connection
fun searchForDevice(): Flow<PolarDeviceInfo>
fun connectToDevice(identifier: String) // throws PolarInvalidArgument
fun disconnectFromDevice(identifier: String) // throws PolarInvalidArgument

// 2. Enable SDK Mode (required on Polar Verity Sense for simultaneous ACC + GYRO streaming)
suspend fun enableSDKMode(identifier: String)
suspend fun disableSDKMode(identifier: String)

// 3. Query supported sensor settings (use PolarDeviceDataType.ACC and PolarDeviceDataType.GYRO)
suspend fun requestStreamSettings(
    identifier: String,
    feature: PolarDeviceDataType
): PolarSensorSetting

// 4. Stream sensor data as Kotlin Flows
fun startAccStreaming(
    identifier: String,
    sensorSetting: PolarSensorSetting
): Flow<PolarAccelerometerData>

fun startGyroStreaming(
    identifier: String,
    sensorSetting: PolarSensorSetting
): Flow<PolarGyroData>
```

### Data Model Access Notes
* `PolarAccelerometerData` contains `samples: List<PolarAccelerometerData.PolarAccelerometerDataSample>` where each sample has `x: Int`, `y: Int`, `z: Int` (in **mG**) and `timeStamp: Long` (in **nanoseconds**).
* `PolarGyroData` contains `samples: List<PolarGyroData.PolarGyroDataSample>` where each sample has `x: Float`, `y: Float`, `z: Float` (in **dps**) and `timeStamp: Long` (in **nanoseconds**).

---

## 2. Sensor Physics & Coordinate System (Lab B:3 Spec)
* **Movement:** Shoulder abduction/adduction from **0°** (arm resting vertically along body) to **90°** (arm raised horizontally parallel to ground), and back to **0°**.
* **Device Axes (Figure 2):**
  * `Y-axis`: Points upward along the length of the device (aligned with the upper arm).
  * `X-axis`: Points right across the screen.
  * `Z-axis`: Points out of the screen toward the user.
* **Algorithm 1 — Linear Acceleration + EWMA Filter:**
  * Compute raw elevation angle $\theta_{\text{acc}}$ from accelerometer components using trigonometry (`atan2`).
  * Smooth with Exponentially Weighted Moving Average:
    $$y(n) = \alpha \cdot x(n) + (1 - \alpha) \cdot y(n - 1)$$
    where $0 \le \alpha \le 1$ ($\alpha = 1$ means no filtering).
* **Algorithm 2 — Sensor Fusion (Complementary Filter):**
  * Combine accelerometer angle $x_1(n)$ with integrated gyroscope angular velocity $x_2(n) = y(n-1) + \omega \cdot \Delta t$:
    $$y(n) = \alpha \cdot x_1(n) + (1 - \alpha) \cdot x_2(n)$$
  * Tune $\alpha$ to prevent gyroscope drift while still reacting quickly to fast (1s) arm movements.

---

## 3. Polar Verity Sense Hardware Context (Option A)
* **Device:** Polar Verity Sense (built-in IMU providing Acceleration in `mG` and Gyroscope in `dps`).
* **Underlying Protocol (PMD Service):**
  * Service UUID: `FB005C80-02E7-F387-1CAD-8ACD2D8DF0C8`
  * Control Point UUID: `FB005C81-02E7-F387-1CAD-8ACD2D8DF0C8`
  * Data MTU UUID: `FB005C82-02E7-F387-1CAD-8ACD2D8DF0C8`
  * Streams use compressed **delta frames** (Frame Type `128`), which the official Polar BLE SDK decodes into standard `(x, y, z)` samples with nanosecond timestamps.
* **Unit Conversions:**
  * Polar ACC returns **milli-g (`mG`)** ($1000\text{ mG} = 1\text{ g} \approx 9.81\text{ m/s}^2$).
  * Polar Gyro returns **degrees per second (`dps`)**—ensure consistent units (`degrees` vs. `radians`) when integrating $\omega \cdot \Delta t$ in Algorithm 2.

---

## 4. CSV Export Format
* **Columns:** `timestamp,algo1_angle_deg,algo2_angle_deg` (plus `latitude,longitude` only if Option B were used—**omit GPS for Option A**).
* **Purpose:** Must be directly plottable in Excel for both the **10-second slow abduction** and **1-second fast abduction** tests required at the oral presentation.

