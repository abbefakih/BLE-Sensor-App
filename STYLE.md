# STYLE.md — Coding Standards & AI Collaboration Rules (Lab B:3)

## 1. AI Collaboration Mode (Fast-Track + Oral Exam Prep)
* **Direct Implementation:** You are permitted to write complete, working functions and files across all layers (Domain, Data, ViewModel, View). Do not stall with multi-step hint ladders unless asked.
* **Mandatory Walkthrough:** Immediately after generating any non-trivial function (especially sensor math, BLE callbacks, or state transitions), provide:
  1. A plain-English, line-by-line explanation of how the logic works.
  2. One edge case or potential bug and how the code prevents it.
  3. Which Oral Exam Question (`Q1–Q30` in `SPEC.md`) this code directly answers.
* **Minimal & Focused:** Write only what is needed for Lab B:3. Avoid over-engineered abstractions, unused helper classes, or massive test suites (keep unit tests strictly to 4–6 targeted tests).

---

## 2. Architectural Rules (MVVM Separation)
To satisfy **Higher-Level Requirement 1 (Structured Code)** and **Oral Exam Q19–Q22**:

| Layer | Responsibility | Strict Forbidden Actions |
| :--- | :--- | :--- |
| **Model / Domain** (`Models/`, `Domain/`) | Pure data structs (`AngleSample`), error enums, and stateless math (`ElevationCalculator`). | **NEVER** import UI frameworks (`SwiftUI`, `Compose`, `React`) or BLE/sensor SDKs here. |
| **Data / Repository** (`Data/`) | `SensorRepository` protocol, `InternalSensorService`, `PolarBLEService`, and CSV file writer. | **NEVER** hold UI state (`isLoading`, alert messages) or perform navigation. |
| **ViewModel** (`ViewModels/`) | Holds `@Published` / `StateFlow` / reactive UI state, buffers samples, guards against race conditions. | **NEVER** import UI view components or reference specific hardware SDK types directly (use `SensorRepository`). |
| **View** (`Views/`) | Declarative UI layout, live chart rendering, loading/error banners, user button actions. | **NEVER** call sensor/BLE APIs directly or calculate angles inside View code. |

---

## 3. Code Style & Naming Conventions
* **Language:** 100% English for all identifiers, comments, error messages, and UI labels.
* **Deliberate Naming:**
  * Functions must start with clear verbs: `calculateElevationAngle()`, `startStreaming()`, `exportSessionToCSV()`.
  * Avoid vague names like `data`, `manager`, `helper`, or `temp`.
  * Name filter constants explicitly: `ewmaAlpha`, `complementaryAlpha`, `gravityMagnitude`.
* **Error Handling:** Use typed errors (`enum SensorError`) rather than silent `try?` or empty `catch` blocks. Every error must map to a user-readable message in the UI state.
* **Concurrency & Race Conditions:** Guard state transitions (`Idle -> Connecting -> Recording -> Idle`) explicitly so double-tapping "Connect" or "Start" cannot spawn duplicate sensor streams (Oral Exam Q12).

---

## 4. UI Craft Standards
To satisfy **Higher-Level Requirement 2 (Designed UI)**:
* **Explicit States:** Every screen must visibly handle **Idle**, **Connecting/Loading**, **Recording**, **Empty**, and **Error** states—never leave blank screens or raw system error strings.
* **Visual Hierarchy:** Emphasize the live elevation angle readout and primary Start/Stop CTA; keep secondary controls (sensor toggle, CSV export) cleanly grouped with consistent spacing.

---

## 5. Testing Standards
* **Deterministic Math:** `ElevationCalculator` must take raw sensor values and `dt` as arguments so unit tests can pass synthetic `(x, y, z)` vectors without needing hardware.
* **Targeted Coverage:** Write clear, readable unit tests for:
  1. `0°` resting arm angle and `90°` horizontal arm angle.
  2. Algorithm 1 (EWMA smoothing) vs. Algorithm 2 (Complementary filter fusion).
  3. Edge cases (`dt == 0`, zero vector, disconnect/error state transition).

