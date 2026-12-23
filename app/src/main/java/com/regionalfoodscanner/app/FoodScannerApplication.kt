package com.regionalfoodscanner.app

import android.app.Application
import android.util.Log
import com.google.firebase.FirebaseApp
import com.regionalfoodscanner.app.data.local.FoodScannerDatabase
import com.regionalfoodscanner.app.data.preferences.UserPreferencesRepository
import com.regionalfoodscanner.app.data.remote.FirebaseAuthManager
import com.regionalfoodscanner.app.data.remote.FirestoreQuotaRepository
import com.regionalfoodscanner.app.data.remote.GeminiFoodAnalyzer
import com.regionalfoodscanner.app.data.remote.RemoteConfigManager
import com.regionalfoodscanner.app.data.repository.DefaultFoodScannerRepository
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository

/**
 * Application entry point holding lightweight manual DI dependencies
 * (keeps APK size well under 20 MB by avoiding heavy reflection frameworks).
 */
class FoodScannerApplication : Application() {

    lateinit var database: FoodScannerDatabase
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var authManager: FirebaseAuthManager
        private set

    lateinit var foodScannerRepository: FoodScannerRepository
        private set

    var isFirebaseConfigured: Boolean = false
        private set

    override fun onCreate() {
        super.onCreate()
        isFirebaseConfigured = initializeFirebaseSafely()

        database = FoodScannerDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        authManager = FirebaseAuthManager()

        val remoteConfigManager = RemoteConfigManager()
        val quotaRepository = FirestoreQuotaRepository(remoteConfigManager)
        val geminiAnalyzer = GeminiFoodAnalyzer(remoteConfigManager)

        foodScannerRepository = DefaultFoodScannerRepository(
            mealDao = database.mealDao(),
            recipeDao = database.offlineRecipeDao(),
            preferencesRepository = preferencesRepository,
            authManager = authManager,
            quotaRepository = quotaRepository,
            geminiAnalyzer = geminiAnalyzer,
            remoteConfigManager = remoteConfigManager,
            isCloudAvailable = { isFirebaseConfigured },
        )
    }

    private fun initializeFirebaseSafely(): Boolean {
        return runCatching {
            val app = FirebaseApp.initializeApp(this)
            if (app != null) {
                AppCheckInitializer.install()
                true
            } else {
                Log.w(TAG, "FirebaseApp unavailable; add app/google-services.json for cloud scans.")
                false
            }
        }.getOrElse { error ->
            Log.w(TAG, "Firebase initialization skipped: ${error.message}")
            false
        }
    }

    private companion object {
        const val TAG = "FoodScannerApp"
    }
}
