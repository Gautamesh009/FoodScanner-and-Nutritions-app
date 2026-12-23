package com.regionalfoodscanner.app.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.OfflineBolt
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.ui.mock.MockMealReviewData
import com.regionalfoodscanner.app.ui.theme.RegionalFoodScannerTheme
import java.util.UUID

/**
 * Stateful route connecting [MealReviewViewModel] to the stateless screen.
 */
@Composable
fun MealReviewRoute(
    viewModel: MealReviewViewModel,
    onOpenCamera: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MealReviewScreen(
        uiState = uiState,
        onOpenCamera = onOpenCamera,
        onLoadSampleMeal = viewModel::loadSampleMeal,
        onSelectGoal = viewModel::selectGoal,
        onUpdateGrams = viewModel::updateIngredientGrams,
        onRemoveIngredient = viewModel::removeIngredient,
        onOpenAddDialog = viewModel::openAddIngredientDialog,
        onDismissAddDialog = viewModel::dismissAddIngredientDialog,
        onAddIngredient = viewModel::addMissingIngredient,
        onSubmitMeal = viewModel::submitConfirmedMeal,
        onResetMeal = viewModel::resetMealReview,
        onDismissError = viewModel::dismissError,
        modifier = modifier,
    )
}

/**
 * Interactive Ingredient Review (Step 2) & Meal Rating (Step 3) Compose screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealReviewScreen(
    uiState: MealReviewUiState,
    onOpenCamera: () -> Unit,
    onLoadSampleMeal: () -> Unit,
    onSelectGoal: (UserGoal) -> Unit,
    onUpdateGrams: (String, Int) -> Unit,
    onRemoveIngredient: (String) -> Unit,
    onOpenAddDialog: () -> Unit,
    onDismissAddDialog: () -> Unit,
    onAddIngredient: (String, Int, Boolean) -> Unit,
    onSubmitMeal: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
    onResetMeal: () -> Unit = {},
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        val message = uiState.errorMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissError()
    }

    if (uiState.showAddIngredientDialog) {
        AddIngredientDialog(
            onDismiss = onDismissAddDialog,
            onAdd = onAddIngredient,
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Meal Review & Rating",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        uiState.quotaStatus?.let { quota ->
                            Text(
                                text = "Scans today: ${quota.usedToday}/${quota.dailyCap}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                actions = {
                    TextButton(
                        onClick = onOpenCamera,
                        enabled = !uiState.isBusy,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = "Scan meal photo",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Scan")
                    }
                },
            )
        },
        bottomBar = {
            if (uiState.ingredients.isNotEmpty() && uiState.scoreResult == null) {
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = onSubmitMeal,
                        enabled = uiState.canSubmitMeal,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .height(52.dp),
                    ) {
                        if (uiState.isSubmittingScore) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Scoring via Flash-Lite...")
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Confirm & Rate Meal")
                        }
                    }
                }
            } else if (uiState.scoreResult != null) {
                Surface(
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onResetMeal,
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(50.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New")
                        }
                        Button(
                            onClick = onOpenCamera,
                            enabled = !uiState.isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Scan Next Meal")
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                DailyBudgetCard(summary = uiState.dailySummary)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Nutrition Goal",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserGoal.entries.forEach { goal ->
                            FilterChip(
                                selected = uiState.selectedGoal == goal,
                                onClick = { onSelectGoal(goal) },
                                enabled = !uiState.isBusy,
                                label = { Text(goal.displayName) },
                            )
                        }
                    }
                }
            }

            if (uiState.isAnalyzingPhoto) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = "Detecting ingredients & hidden fats with Gemini Flash...",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            if (uiState.ingredients.isEmpty() && !uiState.isAnalyzingPhoto) {
                item {
                    EmptyScanCard(
                        onOpenCamera = onOpenCamera,
                        onLoadSampleMeal = onLoadSampleMeal,
                        enabled = !uiState.isBusy,
                    )
                }
            } else {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.mealName.ifBlank { "Detected Meal" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "Local edits: ${uiState.localEditCount} · 0 cloud tokens",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenAddDialog,
                            enabled = !uiState.isBusy,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Item")
                        }
                    }
                }

                if (uiState.hasHiddenEstimates && uiState.scoreResult == null) {
                    item {
                        HiddenFatNoticeBanner(
                            hiddenItemCount = uiState.ingredients.count { it.isHiddenEstimate },
                        )
                    }
                }

                items(
                    items = uiState.ingredients,
                    key = { it.id },
                ) { ingredient ->
                    IngredientRowCard(
                        ingredient = ingredient,
                        enabled = !uiState.isBusy,
                        onUpdateGrams = { grams -> onUpdateGrams(ingredient.id, grams) },
                        onRemove = { onRemoveIngredient(ingredient.id) },
                    )
                }
            }

            uiState.scoreResult?.let { score ->
                item {
                    MealScoreCard(
                        score = score,
                        source = uiState.scoreSource,
                    )
                }
            }

            if (uiState.offlineSuggestions.isNotEmpty()) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.OfflineBolt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offline Suggestions Within Remaining Ceilings",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                items(
                    items = uiState.offlineSuggestions,
                    key = { "sug_${it.id}_${it.name}" },
                ) { recipe ->
                    OfflineSuggestionCard(recipe = recipe)
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun EmptyScanCard(
    onOpenCamera: () -> Unit,
    onLoadSampleMeal: () -> Unit,
    enabled: Boolean,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.padding(20.dp)) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = "Scan a regional or home-cooked meal",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Photo is compressed locally (1024px, ~80% JPEG) before Step 1 detection. " +
                        "All portion edits stay on-device with zero cloud calls.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onOpenCamera,
                        enabled = enabled,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Open Camera")
                    }
                    OutlinedButton(
                        onClick = onLoadSampleMeal,
                        enabled = enabled,
                    ) {
                        Text("Try Sample Meal")
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, name = "Step 2 — Ingredient Review")
@Composable
private fun MealReviewScreenPreview() {
    RegionalFoodScannerTheme {
        MealReviewScreen(
            uiState = MockMealReviewData.reviewingState(),
            onOpenCamera = {},
            onLoadSampleMeal = {},
            onSelectGoal = {},
            onUpdateGrams = { _, _ -> },
            onRemoveIngredient = {},
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onAddIngredient = { _, _, _ -> },
            onSubmitMeal = {},
            onDismissError = {},
        )
    }
}

@Preview(showBackground = true, name = "Step 3 — Meal Rated")
@Composable
private fun MealRatedScreenPreview() {
    RegionalFoodScannerTheme {
        MealReviewScreen(
            uiState = MockMealReviewData.ratedState(),
            onOpenCamera = {},
            onLoadSampleMeal = {},
            onSelectGoal = {},
            onUpdateGrams = { _, _ -> },
            onRemoveIngredient = {},
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onAddIngredient = { _, _, _ -> },
            onSubmitMeal = {},
            onDismissError = {},
        )
    }
}

@Preview(showBackground = true, name = "In-Flight — Submit Disabled")
@Composable
private fun MealSubmittingPreview() {
    RegionalFoodScannerTheme {
        MealReviewScreen(
            uiState = MockMealReviewData.submittingState(),
            onOpenCamera = {},
            onLoadSampleMeal = {},
            onSelectGoal = {},
            onUpdateGrams = { _, _ -> },
            onRemoveIngredient = {},
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onAddIngredient = { _, _, _ -> },
            onSubmitMeal = {},
            onDismissError = {},
        )
    }
}

@Preview(showBackground = true, name = "Empty — Ready to Scan")
@Composable
private fun MealEmptyScreenPreview() {
    RegionalFoodScannerTheme {
        MealReviewScreen(
            uiState = MockMealReviewData.emptyState(),
            onOpenCamera = {},
            onLoadSampleMeal = {},
            onSelectGoal = {},
            onUpdateGrams = { _, _ -> },
            onRemoveIngredient = {},
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onAddIngredient = { _, _, _ -> },
            onSubmitMeal = {},
            onDismissError = {},
        )
    }
}

@Preview(showBackground = true, name = "Interactive — Local Mock Flow")
@Composable
private fun MealReviewInteractivePreview() {
    var state by remember { mutableStateOf(MockMealReviewData.reviewingState()) }
    RegionalFoodScannerTheme {
        MealReviewScreen(
            uiState = state,
            onOpenCamera = { state = MockMealReviewData.reviewingState() },
            onLoadSampleMeal = { state = MockMealReviewData.reviewingState() },
            onSelectGoal = { goal ->
                state = state.copy(selectedGoal = goal, scoreResult = null, scoreSource = null)
            },
            onUpdateGrams = { id, grams ->
                state = state.copy(
                    ingredients = state.ingredients.map {
                        if (it.id == id) it.copy(grams = grams, wasUserEdited = true) else it
                    },
                    localEditCount = state.localEditCount + 1,
                    scoreResult = null,
                    scoreSource = null,
                )
            },
            onRemoveIngredient = { id ->
                state = state.copy(
                    ingredients = state.ingredients.filterNot { it.id == id },
                    localEditCount = state.localEditCount + 1,
                    scoreResult = null,
                    scoreSource = null,
                )
            },
            onOpenAddDialog = { state = state.copy(showAddIngredientDialog = true) },
            onDismissAddDialog = { state = state.copy(showAddIngredientDialog = false) },
            onAddIngredient = { name, grams, isHidden ->
                state = state.copy(
                    ingredients = state.ingredients + ConfirmedIngredient(
                        id = "preview_${UUID.randomUUID()}",
                        name = name,
                        grams = grams,
                        isHiddenEstimate = isHidden,
                        wasUserEdited = true,
                    ),
                    localEditCount = state.localEditCount + 1,
                    showAddIngredientDialog = false,
                    scoreResult = null,
                    scoreSource = null,
                )
            },
            onSubmitMeal = {
                state = state.copy(
                    scoreResult = MockMealReviewData.sampleScore,
                    scoreSource = MealSource.REPEAT_CACHE,
                )
            },
            onResetMeal = { state = MockMealReviewData.emptyState() },
            onDismissError = { state = state.copy(errorMessage = null) },
        )
    }
}

@Preview(showBackground = true, name = "Dark Mode — Meal Rated")
@Composable
private fun MealReviewDarkPreview() {
    RegionalFoodScannerTheme(darkTheme = true) {
        MealReviewScreen(
            uiState = MockMealReviewData.ratedState(),
            onOpenCamera = {},
            onLoadSampleMeal = {},
            onSelectGoal = {},
            onUpdateGrams = { _, _ -> },
            onRemoveIngredient = {},
            onOpenAddDialog = {},
            onDismissAddDialog = {},
            onAddIngredient = { _, _, _ -> },
            onSubmitMeal = {},
            onDismissError = {},
        )
    }
}
