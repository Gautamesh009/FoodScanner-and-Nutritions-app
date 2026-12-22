# ANTIGRAVITY.md — Regional AI Food Scanner & Macro Balancer (Android)

## 1. Project Context & Mission
You are assisting in building a lightweight (< 20 MB APK), photo-first Android fitness and nutrition tracking app tailored to regional and home-cooked meals (specifically Indian diets alongside general foods).

* **Core Value:** Fast photo-based ingredient detection, human-in-the-loop crosschecking, goal-based calorie & macro scoring (`FAT_LOSS`, `MUSCLE_GAIN`, `MAINTENANCE`), and offline daily macro balancing.
* **Priority:** Minimize cloud token consumption using a hybrid architecture (Cloud Gemini Flash/Flash-Lite + Local RoomDB/On-device processing).

## 2. Tech Stack & Architecture
* **Language & UI:** 100% Kotlin, Jetpack Compose, Material 3, MVVM + Unidirectional Data Flow (`StateFlow`), Coroutines (`.await()`).
* **Local Persistence:** RoomDB (meal logs, repeat-meal cache, offline recipe database < 2 MB) + Preferences DataStore (goals, calorie/macro targets, flags).
* **Camera:** CameraX with local bitmap compression (`1024px` max width, ~`80%` JPEG) before upload.
* **Serverless Backend (Firebase):**
  * **Firebase BoM:** Use main Firebase Kotlin SDKs (do NOT use legacy `-ktx` modules).
  * **Firebase AI Logic SDK:** Direct client-to-Gemini calls with strict Structured JSON `Schema`.
  * **Firebase App Check:** Play Integrity (prod) + Debug provider (dev).
  * **Firebase Auth:** Silent `signInAnonymously()` on launch + optional Google Sign-In linking.
  * **Cloud Firestore:** Per-user `users/{uid}` document with atomic `FieldValue.increment(1)` scan counters and ownership security rules (`request.auth.uid == userId`).
  * **Firebase Remote Config:** Live model strings, prompts, and daily quota caps.
* **Offline / On-Device Tier:** ML Kit GenAI (Gemini Nano via AICore) where supported + universal RoomDB macro-balancing recipe matcher fallback.

## 3. Core Workflow Rules (Do Not Violate)
1. **Two-Tier AI Model Strategy:**
   * **Step 1 (Photo -> Ingredients):** Use **Gemini Flash** (multimodal) *only* for initial photo ingredient detection and hidden fat estimation (`isHiddenEstimate`).
   * **Step 2 (Local Crosscheck):** User adjusts grams, removes items, or adds missing items locally. Zero cloud calls during edits.
   * **Step 3 (Final List -> Macros & Score):** Use **Gemini Flash-Lite** (text-only) once on the confirmed ingredient list to return `calories`, `protein`, `carbs`, `fats`, `fiber`, `1.0–5.0` goal score, and 1 actionable tip.
2. **Firebase AI Logic Thinking Parameter:** Use valid levels (`LOW`, `MEDIUM`, `HIGH`). Never pass `MINIMAL` or legacy `thinkingBudget`.
3. **Structured JSON Only:** Never parse free-form LLM prose. Always enforce JSON schemas mapping to `@Serializable` Kotlin data classes.
4. **Calorie & Macro Tracking:** Every meal updates RoomDB daily **Calories Consumed vs. Remaining** and **Protein Consumed vs. Remaining**. Recipe suggestions must fit both ceilings offline.

## 4. Coding & Security Guardrails
* **No Hardcoded Keys:** Never place API keys in source code or `local.properties` shipped in the APK.
* **APK Size:** Never bundle large `.task` LLM weights inside the APK.
* **UI Safety:** Disable scan/submit buttons while network requests are in flight to prevent duplicate paid API calls.
* **Modular Steps:** When generating files, build clean vertical slices (Data Models -> Repository -> ViewModel -> Compose UI with `@Preview`).
