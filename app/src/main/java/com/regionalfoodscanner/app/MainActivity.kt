package com.regionalfoodscanner.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.initialize
import com.regionalfoodscanner.app.ui.camera.CameraCaptureScreen
import com.regionalfoodscanner.app.ui.review.MealReviewRoute
import com.regionalfoodscanner.app.ui.review.MealReviewViewModel
import com.regionalfoodscanner.app.ui.theme.RegionalFoodScannerTheme

class MainActivity : ComponentActivity() {

    private val reviewViewModel: MealReviewViewModel by viewModels {
        val app = application as FoodScannerApplication
        MealReviewViewModel.Factory(app.foodScannerRepository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Firebase.initialize(this)
        Firebase.appCheck.installAppCheckProviderFactory(
            DebugAppCheckProviderFactory.getInstance(),
        )
        enableEdgeToEdge()



        setContent {
            RegionalFoodScannerTheme {
                var showCamera by rememberSaveable { mutableStateOf(false) }
                val uiState by reviewViewModel.uiState.collectAsStateWithLifecycle()

                if (showCamera) {
                    CameraCaptureScreen(
                        isProcessing = uiState.isAnalyzingPhoto,
                        onPhotoCompressed = { compressedJpeg ->
                            showCamera = false
                            reviewViewModel.analyzeMealPhoto(compressedJpeg)
                        },
                        onNavigateBack = { showCamera = false },
                    )
                } else {
                    MealReviewRoute(
                        viewModel = reviewViewModel,
                        onOpenCamera = { showCamera = true },
                    )
                }
            }
        }
    }
}
