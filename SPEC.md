# SPEC.md — Shoulder Elevation Monitor (Lab B:3)

## 1. AI Meta-Instructions (READ FIRST)
> **STRICT RULES FOR AI ASSISTANT:**
> 1. Read `SPEC.md`, `STYLE.md`, and `CONTEXT.md` before writing any response or code. If the student's request conflicts with these files, point out the conflict and let the student decide.
> 2. **Language:** All code, comments, commit messages, and documentation must be in **English**.
> 3. **Boundaries:** Never write Core business logic (angle math, EWMA filter, complementary filter) without following the Hint Ladder in `STYLE.md`.
> 4. **Integrity:** Never write test results in `TEST_REPORT.md` or draft `REFLECTION.md`.
> 5. **End-of-Session Ritual:** Remind the student to run Section 9 at the end of every session.

---

## 2. Project Facts

| Course | Lab | Platform | UI Framework | Extension Choice | Target Grade |
| :--- | :--- | :--- | :--- | :--- | :--- |
| HI1033 / CM2023 | Lab B:3 | [iOS / Android / React Native] | [SwiftUI / Jetpack Compose / Expo] | Option A (Bluetooth: Polar Verity Sense) | A |

---

## 3. Requirements Checklist
*Note: Update status to `[x]` only after implementation, and unit testing.*

### Basic Requirements (1 Point)

| ID | Requirement | Status |
| :--- | :--- | :--- |
| **B-01** | Connect to internal phone sensors (accelerometer + gyroscope) and start/stop recording. | [ ] |
| **B-02** | Compute arm elevation angle (0° rest to 90° horizontal) using **Algorithm 1** (Linear acceleration + EWMA filter). | [ ] |
| **B-03** | Compute arm elevation angle using **Algorithm 2** (Sensor fusion: Complementary filter combining linear acceleration + gyroscope). | [ ] |
| **B-04** | Export recorded session data (timestamps, Algorithm 1 angles, Algorithm 2 angles) as a `.csv` file. | [ ] |
| **B-05** | *(Choose at least one)* Live continuously updated graph during and after measurement / Local database storage with history view / Background recording with active notification. | [ ] |

### Higher-Level & Extension Requirements (2 Points)

| ID | Requirement | Status |
| :--- | :--- | :--- |
| **H-01** | **Architecture:** Clean MVVM separation (View, ViewModel, Model/Repository). Sensor/BLE logic is decoupled from UI. | [ ] |
| **H-02** | **UI Craft:** Designed interface with clear visual hierarchy, consistent spacing, and explicit loading, empty, and error states. | [ ] |
| **H-03** | **Option A (Bluetooth):** Scan, connect, and stream IMU data from Polar Verity Sense (or switch to internal sensors) with timeout/disconnect handling. | [ ] |
| **H-04** | **Testing:** Unit tests and mutation tests verified on a physical device or official simulator/emulator. | [ ] |

---

## 4. Component Specs (Spec-First Principle)
*Write the spec here BEFORE coding any component.*

### `ElevationCalculator` (Core)
* **Purpose:** Convert raw 3-axis accelerometer `(x, y, z)` and gyroscope `(gx, gy, gz)` readings into shoulder elevation angles (0°–90°) using Algorithm 1 (EWMA) and Algorithm 2 (Complementary Filter).
* **Inputs:** `ax, ay, az` (m/s² or g), `gx, gy, gz` (rad/s or dps), `dt` (seconds), `alpha` (0.0–1.0).
* **Outputs:** `AngleSample(timestamp, algo1Angle, algo2Angle)`
* **Edge Cases:** `dt == 0` (first sample), zero gravity vector `(0,0,0)`, sudden fast motion (1s abduction), sensor noise at rest.
* **Linked Requirements:** `B-02`, `B-03`

### `SensorRepository` (Support)
* **Purpose:** Abstract internal phone sensors and Polar BLE SDK behind a unified protocol/interface so the ViewModel does not know which hardware source is active.
* **Inputs:** Sensor source selection (`Internal` vs. `PolarBLE`), start/stop commands.
* **Outputs:** Stream/Publisher of raw IMU frames + connection/error states.
* **Edge Cases:** Bluetooth off, connection timeout, mid-recording disconnect, missing sensor permissions.
* **Linked Requirements:** `B-01`, `H-01`, `H-03`

### `MeasurementViewModel` (Support)
* **Purpose:** Manage UI state (`Idle`, `Connecting`, `Recording`, `Error`), buffer samples during a session, and trigger CSV export.
* **Inputs:** User intents (`connect()`, `startRecording()`, `stopRecording()`, `exportCSV()`).
* **Outputs:** Published UI state, live chart data points, CSV file URL/content.
* **Edge Cases:** Rapid start/stop taps (race conditions), switching sensors while recording, exporting an empty session.
* **Linked Requirements:** `B-04`, `B-05`, `H-01`, `H-02`

---

## 5. Open Questions
* [ ] Confirm whether official Polar BLE SDK is permitted on Canvas or if raw CoreBluetooth/Android BLE is required.
* [ ] Determine optimal $\alpha$ values for Algorithm 1 (EWMA) and Algorithm 2 (Complementary filter) through 10s slow and 1s fast test runs.
* [ ] Verify device mounting orientation (Figure 2 axes: which axis aligns with the upper arm?).

---

## 6. Decision Log

| Date | Decision | Rationale / Trade-off |
| :--- | :--- | :--- |
| YYYY-MM-DD | Chose [Platform] and Option A (Polar Verity Sense) | Matches available hardware and native SDK support. |
| YYYY-MM-DD | Wrapped sensor sources behind a `SensorRepository` interface | Keeps ViewModel testable without physical Bluetooth hardware (answers Oral Exam Q20 & Q21). |

---


## 7. Plan and Status

| Session | Goal | Status |
| :--- | :--- | :--- |
| 1 | Project setup, MVVM skeleton, `SPEC.md` & `STYLE.md` | In Progress |
| 2 | Core math: `ElevationCalculator` (EWMA + Complementary filter) + unit tests | Pending |
| 3 | Internal sensor streaming + live UI graph + CSV export | Pending |
| 4 | Polar Verity Sense integration + error/timeout states + mutation tests | Pending |

---

## 8. End-of-Session Ritual
Run these steps before closing every AI session:
1. **Summarize:** Write 1–2 sentences on what was coded, tested, or designed.
2. **Update Plan:** Update Section 8 status.
3. **Tick Requirements:** Mark completed items in Section 3.
4. **Log Decisions:** Add any new architectural trade-offs to Section 6.
5. **Map Exam Questions:** Add file/line numbers to Section 7.
6. **Update Docs:** Student logs session in `docs/LLM_PROCESS.md` and adds private notes to `docs/REFLECTION.md`.

---

## 9. Final Submission Checklist
- [ ] All required `B-*` and `H-*` items checked off in Section 3
- [ ] Unit tests + mutation tests documented in `docs/TEST_REPORT.md`
- [ ] `README.md` explains architecture clearly at project root
- [ ] `docs/LLM_PROCESS.md` complete (written by student)
- [ ] `docs/REFLECTION.md` complete (~0.5 page, private notes deleted, written by student)

