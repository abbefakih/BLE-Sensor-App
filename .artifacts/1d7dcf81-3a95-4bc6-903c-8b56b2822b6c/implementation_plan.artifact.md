# Add Room Database, History View, and Background Recording

This plan outlines the architectural changes required to add a local SQLite database (Room), a secondary History view, and a Foreground Service to allow the app to continue recording sensor data when minimized.

## User Review Required

> [!WARNING]
> **Android 14 Foreground Service Permissions**
> Android 14 imposes strict rules on background services. We will need to add new permissions (`FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_CONNECTED_DEVICE` / `FOREGROUND_SERVICE_LOCATION`) to the `AndroidManifest.xml`. You will need to accept these when running the app.

> [!IMPORTANT]
> **Architecture Shift**
> Currently, the `MeasurementViewModel` manages the recording loop. With background recording, we must move the active recording loop into an Android `Service` component. The ViewModel will then observe the state of this Service and the Room database.

## Open Questions

> [!NOTE]
> Do you want to use Jetpack Navigation to switch between the Live Measurement Screen and the History Screen, or would you prefer a simple Tabbed layout (e.g., a Bottom Navigation Bar)? I will default to a simple Tabbed layout for ease of use during the oral presentation unless you specify otherwise.

## Proposed Changes

### 1. Build Dependencies
#### [MODIFY] [build.gradle.kts](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/build.gradle.kts)
- Add dependencies for Room (`androidx.room:room-runtime`, `androidx.room:room-ktx`, `androidx.room:room-compiler`).
- Add dependencies for Jetpack Navigation (`androidx.navigation:navigation-compose`).

### 2. Database Layer (Room)
#### [NEW] [SessionEntity.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/data/db/SessionEntity.kt)
- Define a table to store the session metadata (start time, source type, duration).
#### [NEW] [AngleSampleEntity.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/data/db/AngleSampleEntity.kt)
- Define a table to store each individual angle sample, linked by a foreign key to the Session.
#### [NEW] [SensorDao.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/data/db/SensorDao.kt)
- SQL queries to insert data and retrieve history.
#### [NEW] [AppDatabase.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/data/db/AppDatabase.kt)
- The Room database configuration.

### 3. Background Service
#### [NEW] [RecordingService.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/data/RecordingService.kt)
- An Android Foreground Service that displays a persistent notification ("Recording in progress...").
- Orchestrates the `SensorRepository` and writes the incoming flow directly into the `AppDatabase`.
#### [MODIFY] [AndroidManifest.xml](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/AndroidManifest.xml)
- Declare the `<service>` and the new background permissions.

### 4. UI and ViewModels
#### [MODIFY] [MeasurementViewModel.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/viewmodel/MeasurementViewModel.kt)
- Refactor to send "start/stop" intents to the `RecordingService` instead of running the Coroutine itself.
- Observe the Room database for live updates.
#### [NEW] [HistoryScreen.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/ui/HistoryScreen.kt)
- A new View listing past sessions.
- Clicking a session opens its graph and provides the "Export CSV" button for old results.
#### [MODIFY] [MainActivity.kt](file:///home/johannes/AndroidStudioProjects/BLE_Sensor_Application/app/src/main/java/com/example/ble_sensor_application/MainActivity.kt)
- Add a simple Compose Navigation graph to swap between the Live screen and History screen.

## Verification Plan

### Automated Tests
- Run existing `ElevationCalculatorTest` to ensure math remains untouched.

### Manual Verification
1. Start a recording using the Internal Sensor.
2. Minimize the app (go to the Android home screen).
3. Verify the persistent notification is visible in the status bar.
4. Re-open the app and verify the graph is still drawing and hasn't lost data.
5. Stop the recording.
6. Navigate to the "History" tab and verify the session appears in the database.
7. Tap "Export" on the historical session to verify CSV export still works.