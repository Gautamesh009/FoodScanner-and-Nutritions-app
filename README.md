# Regional AI Food Scanner & Macro Balancer (Android)

Lightweight (< 20 MB APK), photo-first Android nutrition tracker tailored to regional Indian and everyday home-cooked meals. Built with 100% Kotlin, Jetpack Compose, Material 3, RoomDB, DataStore, CameraX, and Firebase (AI Logic, App Check, Anonymous Auth, Firestore, Remote Config).

## Architecture Overview

1. **Step 1 — Photo → Ingredients (`Gemini Flash`, multimodal)**
   - CameraX captures a meal photo and `ImageCompressor` downscales it locally (`<= 1024px` wide, `~80%` JPEG, EXIF-aware) before upload.
   - `GeminiFoodAnalyzer.detectIngredients()` enforces `GeminiSchemas.detectIngredientsSchema` and returns `DetectIngredientsResponse` with `isHiddenEstimate` flags for inferred ghee/tadka oil.
2. **Step 2 — Human-in-the-Loop Crosscheck (local only, 0 cloud calls)**
   - Users adjust grams, remove items, or add missing ingredients in `MealReviewScreen`.
   - `MealReviewViewModel` updates `StateFlow<MealReviewUiState>` purely on-device.
3. **Step 3 — Confirmed List → Macros & Score (`Gemini Flash-Lite`, text-only)**
   - Checks `repeat_meal_cache` in RoomDB first (normalized sorted ingredients rounded to nearest 5g = 0 tokens on repeat home-cooked meals).
   - Otherwise calls `GeminiFoodAnalyzer.scoreConfirmedMeal()` with strict `GeminiSchemas.mealScoreSchema` and returns `calories`, `proteinGrams`, `carbsGrams`, `fatsGrams`, `fiberGrams`, `goalScore` (`1.0–5.0`), and 1 `actionableTip`.
4. **Offline Daily Macro Balancing**
   - Every logged meal updates daily **Calories Consumed vs. Remaining** and **Protein Consumed vs. Remaining** via RoomDB `Flow`.
   - `OfflineRecipeMatcher` filters the compact local recipe catalog so suggestions never overshoot **either** remaining ceiling.

## Firebase Setup (Required for Cloud Scans)

The app runs in **Sample / Offline Demo Mode** out of the box without any keys. To enable live Gemini scans:

1. Create a Firebase project and register Android app `com.regionalfoodscanner.app` (and `.debug` for debug builds).
2. Download `google-services.json` and place it at `app/google-services.json` (**do not commit it**).
3. Uncomment `alias(libs.plugins.google.services)` in `app/build.gradle.kts`.
4. Enable **Firebase AI Logic (Gemini Developer API)**, **Anonymous Authentication**, **Cloud Firestore**, **Remote Config**, and **App Check** (Play Integrity for prod, Debug provider for dev).
5. Deploy [firestore.rules](firestore.rules) to enforce `request.auth.uid == userId` and atomic counter validation.

## Guardrails Enforced

- **No legacy `-ktx` Firebase modules** — uses `firebase-bom:35.3.0` main Kotlin SDKs.
- **No `MINIMAL` or `thinkingBudget`** — `SupportedThinkingLevel` strictly allows `LOW`, `MEDIUM`, `HIGH`.
- **Structured JSON only** — every Gemini response uses `responseSchema` + `kotlinx.serialization`.
- **No hardcoded keys / no bundled `.task` weights** — keeps APK small and secrets out of source.
- **Duplicate-call protection** — scan and submit buttons disable while requests are in flight.
- **Debug/Release App Check split** — `src/debug` uses `DebugAppCheckProviderFactory`; `src/release` uses `PlayIntegrityAppCheckProviderFactory`.

## Next Steps

- Sync Gradle in Android Studio (`JDK 17+` / `21`) and run `./gradlew testDebugUnitTest`.
- Add `app/google-services.json` to test end-to-end Firebase Anonymous Auth, App Check, Remote Config, and Gemini Flash/Flash-Lite calls.
- Optional: wire ML Kit GenAI (Gemini Nano via AICore) as an on-device tier ahead of the universal RoomDB fallback.
