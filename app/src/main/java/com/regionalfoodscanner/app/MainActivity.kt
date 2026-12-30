package com.regionalfoodscanner.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.regionalfoodscanner.app.ui.camera.CameraCaptureScreen
import com.regionalfoodscanner.app.ui.history.MealHistoryRoute
import com.regionalfoodscanner.app.ui.history.MealHistoryViewModel
import com.regionalfoodscanner.app.ui.insights.InsightsRoute
import com.regionalfoodscanner.app.ui.insights.InsightsViewModel
import com.regionalfoodscanner.app.ui.review.MealReviewRoute
import com.regionalfoodscanner.app.ui.review.MealReviewViewModel
import com.regionalfoodscanner.app.ui.settings.FirebaseAccountLinker
import com.regionalfoodscanner.app.ui.settings.SettingsRoute
import com.regionalfoodscanner.app.ui.settings.SettingsViewModel
import com.regionalfoodscanner.app.ui.theme.RegionalFoodScannerTheme

private enum class AppDestination(val label: String) {
    REVIEW("Review"),
    HISTORY("History"),
    INSIGHTS("Insights"),
    SETTINGS("Settings"),
}

class MainActivity : ComponentActivity() {

    private val reviewViewModel: MealReviewViewModel by viewModels {
        val app = application as FoodScannerApplication
        MealReviewViewModel.Factory(app.foodScannerRepository)
    }

    private val historyViewModel: MealHistoryViewModel by viewModels {
        val app = application as FoodScannerApplication
        MealHistoryViewModel.Factory(app.foodScannerRepository)
    }

    private val insightsViewModel: InsightsViewModel by viewModels {
        val app = application as FoodScannerApplication
        InsightsViewModel.Factory(app.foodScannerRepository)
    }

    private val settingsViewModel: SettingsViewModel by viewModels {
        val app = application as FoodScannerApplication
        SettingsViewModel.Factory(
            repository = app.foodScannerRepository,
            accountLinker = FirebaseAccountLinker(
                authManager = app.authManager,
                isCloudAvailable = { app.isFirebaseConfigured },
            ),
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            RegionalFoodScannerTheme {
                var showCamera by rememberSaveable { mutableStateOf(false) }
                var destination by rememberSaveable { mutableStateOf(AppDestination.REVIEW) }
                val uiState by reviewViewModel.uiState.collectAsStateWithLifecycle()

                if (showCamera) {
                    CameraCaptureScreen(
                        isProcessing = uiState.isAnalyzingPhoto,
                        onPhotoCompressed = { compressedJpeg ->
                            showCamera = false
                            destination = AppDestination.REVIEW
                            reviewViewModel.analyzeMealPhoto(compressedJpeg)
                        },
                        onNavigateBack = { showCamera = false },
                    )
                } else {
                    Scaffold(
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = destination == AppDestination.REVIEW,
                                    onClick = { destination = AppDestination.REVIEW },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.RestaurantMenu,
                                            contentDescription = "Review meal",
                                        )
                                    },
                                    label = { Text(AppDestination.REVIEW.label) },
                                )
                                NavigationBarItem(
                                    selected = destination == AppDestination.HISTORY,
                                    onClick = { destination = AppDestination.HISTORY },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.History,
                                            contentDescription = "History and offline recipes",
                                        )
                                    },
                                    label = { Text(AppDestination.HISTORY.label) },
                                )
                                NavigationBarItem(
                                    selected = destination == AppDestination.INSIGHTS,
                                    onClick = { destination = AppDestination.INSIGHTS },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.BarChart,
                                            contentDescription = "Weekly insights",
                                        )
                                    },
                                    label = { Text(AppDestination.INSIGHTS.label) },
                                )
                                NavigationBarItem(
                                    selected = destination == AppDestination.SETTINGS,
                                    onClick = { destination = AppDestination.SETTINGS },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Outlined.Tune,
                                            contentDescription = "Profile and settings",
                                        )
                                    },
                                    label = { Text(AppDestination.SETTINGS.label) },
                                )
                            }
                        },
                    ) { outerPadding ->
                        Box(modifier = Modifier.padding(outerPadding)) {
                            when (destination) {
                                AppDestination.REVIEW -> MealReviewRoute(
                                    viewModel = reviewViewModel,
                                    onOpenCamera = { showCamera = true },
                                )
                                AppDestination.HISTORY -> MealHistoryRoute(
                                    viewModel = historyViewModel,
                                    onOpenScanner = { destination = AppDestination.REVIEW },
                                )
                                AppDestination.INSIGHTS -> InsightsRoute(
                                    viewModel = insightsViewModel,
                                )
                                AppDestination.SETTINGS -> SettingsRoute(
                                    viewModel = settingsViewModel,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
