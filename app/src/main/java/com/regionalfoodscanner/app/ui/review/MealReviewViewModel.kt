package com.regionalfoodscanner.app.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import com.regionalfoodscanner.app.ui.mock.MockMealReviewData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.UUID

/**
 * Immutable UI state for the Interactive Ingredient Review & Meal Rating flow.
 * `isAnalyzingPhoto` and `isSubmittingScore` disable action buttons while
 * network requests are in flight to prevent duplicate paid API calls.
 */
data class MealReviewUiState(
    val mealName: String = "",
    val cuisineTag: String = "Indian Home-Cooked",
    val selectedGoal: UserGoal = UserGoal.FAT_LOSS,
    val ingredients: List<ConfirmedIngredient> = emptyList(),
    val dailySummary: DailyMacroSummary = DailyMacroSummary(
        epochDay = LocalDate.now().toEpochDay(),
        targets = MacroTargets(),
        caloriesConsumed = 0,
        proteinConsumed = 0.0,
        carbsConsumed = 0.0,
        fatsConsumed = 0.0,
        fiberConsumed = 0.0,
        mealsLoggedCount = 0,
    ),
    val quotaStatus: ScanQuotaStatus? = null,
    val scoreResult: MealScoreResponse? = null,
    val scoreSource: MealSource? = null,
    val offlineSuggestions: List<RecipeSuggestion> = emptyList(),
    val isAnalyzingPhoto: Boolean = false,
    val isSubmittingScore: Boolean = false,
    val localEditCount: Int = 0,
    val errorMessage: String? = null,
    val showAddIngredientDialog: Boolean = false,
) {
    val isBusy: Boolean get() = isAnalyzingPhoto || isSubmittingScore
    val canSubmitMeal: Boolean get() = ingredients.isNotEmpty() && !isBusy && scoreResult == null
    val hasHiddenEstimates: Boolean get() = ingredients.any { it.isHiddenEstimate }
}

class MealReviewViewModel(
    private val repository: FoodScannerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(MealReviewUiState())
    val uiState: StateFlow<MealReviewUiState> = _uiState.asStateFlow()

    init {
        observeDailySummary()
        loadInitialSession()
    }

    private fun observeDailySummary() {
        viewModelScope.launch {
            repository.observeTodaySummary().collect { summary ->
                val suggestions = repository.getOfflineSuggestions(
                    remainingCalories = summary.caloriesRemaining,
                    remainingProteinGrams = summary.proteinRemaining,
                    goal = summary.targets.goal,
                )
                _uiState.update { state ->
                    state.copy(
                        dailySummary = summary,
                        selectedGoal = summary.targets.goal,
                        offlineSuggestions = suggestions,
                    )
                }
            }
        }
    }

    private fun loadInitialSession() {
        viewModelScope.launch {
            val quota = repository.ensureSessionAndQuota()
            _uiState.update { it.copy(quotaStatus = quota) }
        }
    }

    /**
     * Step 1: Sends compressed JPEG (<= 1024px, ~80% quality) to Gemini Flash.
     */
    fun analyzeMealPhoto(compressedJpeg: ByteArray) {
        if (_uiState.value.isBusy) return

        _uiState.update {
            it.copy(
                isAnalyzingPhoto = true,
                scoreResult = null,
                scoreSource = null,
                errorMessage = null,
            )
        }

        viewModelScope.launch {
            repository.detectIngredientsFromPhoto(compressedJpeg)
                .onSuccess { detected ->
                    applyDetectedResponse(detected)
                    val refreshedQuota = repository.ensureSessionAndQuota()
                    if (refreshedQuota != null) {
                        _uiState.update { it.copy(quotaStatus = refreshedQuota) }
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isAnalyzingPhoto = false,
                            errorMessage = error.message ?: "Photo analysis failed. Try again.",
                        )
                    }
                }
        }
    }

    /**
     * Loads realistic Indian home-cooked sample data locally (0 cloud calls)
     * for quick demos or devices without `google-services.json`.
     */
    fun loadSampleMeal() {
        if (_uiState.value.isBusy) return
        applyDetectedResponse(MockMealReviewData.sampleDetectedResponse)
    }

    // ---- Step 2: Purely local human-in-the-loop edits (ZERO cloud calls) ----

    fun updateIngredientGrams(ingredientId: String, newGrams: Int) {
        if (_uiState.value.isBusy) return
        val clamped = newGrams.coerceIn(1, MAX_INGREDIENT_GRAMS)
        _uiState.update { state ->
            state.copy(
                ingredients = state.ingredients.map { item ->
                    if (item.id == ingredientId) {
                        item.copy(grams = clamped, wasUserEdited = true)
                    } else {
                        item
                    }
                },
                localEditCount = state.localEditCount + 1,
                scoreResult = null,
                scoreSource = null,
            )
        }
    }

    fun removeIngredient(ingredientId: String) {
        if (_uiState.value.isBusy) return
        _uiState.update { state ->
            state.copy(
                ingredients = state.ingredients.filterNot { it.id == ingredientId },
                localEditCount = state.localEditCount + 1,
                scoreResult = null,
                scoreSource = null,
            )
        }
    }

    fun openAddIngredientDialog() {
        _uiState.update { it.copy(showAddIngredientDialog = true) }
    }

    fun dismissAddIngredientDialog() {
        _uiState.update { it.copy(showAddIngredientDialog = false) }
    }

    fun addMissingIngredient(name: String, grams: Int, isHiddenFat: Boolean) {
        val cleanName = name.trim()
        if (cleanName.isEmpty() || grams <= 0) return

        val added = ConfirmedIngredient(
            id = "custom_${UUID.randomUUID()}",
            name = cleanName,
            grams = grams.coerceIn(1, MAX_INGREDIENT_GRAMS),
            isHiddenEstimate = isHiddenFat,
            wasUserEdited = true,
        )
        _uiState.update { state ->
            state.copy(
                ingredients = state.ingredients + added,
                localEditCount = state.localEditCount + 1,
                showAddIngredientDialog = false,
                scoreResult = null,
                scoreSource = null,
            )
        }
    }

    fun selectGoal(goal: UserGoal) {
        viewModelScope.launch {
            repository.updateGoal(goal)
            _uiState.update { state ->
                state.copy(
                    selectedGoal = goal,
                    scoreResult = null,
                    scoreSource = null,
                )
            }
        }
    }

    // ---- Step 3: Single Gemini Flash-Lite text call (or repeat-meal cache) ----

    fun submitConfirmedMeal() {
        val snapshot = _uiState.value
        if (snapshot.isBusy || snapshot.ingredients.isEmpty()) return

        _uiState.update { it.copy(isSubmittingScore = true, errorMessage = null) }

        viewModelScope.launch {
            repository.scoreAndLogConfirmedMeal(
                mealName = snapshot.mealName.ifBlank { "Home-Cooked Meal" },
                cuisineTag = snapshot.cuisineTag,
                ingredients = snapshot.ingredients,
                userGoal = snapshot.selectedGoal,
            ).onSuccess { result ->
                _uiState.update { state ->
                    state.copy(
                        isSubmittingScore = false,
                        scoreResult = result.score,
                        scoreSource = result.source,
                        quotaStatus = result.updatedQuota ?: state.quotaStatus,
                    )
                }
            }.onFailure { error ->
                _uiState.update {
                    it.copy(
                        isSubmittingScore = false,
                        errorMessage = error.message ?: "Unable to score meal right now.",
                    )
                }
            }
        }
    }

    fun resetMealReview() {
        if (_uiState.value.isBusy) return
        _uiState.update { state ->
            state.copy(
                mealName = "",
                cuisineTag = "Indian Home-Cooked",
                ingredients = emptyList(),
                scoreResult = null,
                scoreSource = null,
                localEditCount = 0,
                errorMessage = null,
                showAddIngredientDialog = false,
            )
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    private fun applyDetectedResponse(detected: DetectIngredientsResponse) {
        val mapped = detected.ingredients.mapIndexed { index, item ->
            ConfirmedIngredient(
                id = "det_${index}_${item.name.hashCode()}",
                name = item.name,
                grams = item.estimatedGrams.coerceAtLeast(1),
                isHiddenEstimate = item.isHiddenEstimate,
                wasUserEdited = false,
            )
        }
        _uiState.update { state ->
            state.copy(
                mealName = detected.mealName,
                cuisineTag = detected.cuisineTag,
                ingredients = mapped,
                isAnalyzingPhoto = false,
                localEditCount = 0,
                scoreResult = null,
                scoreSource = null,
                errorMessage = null,
            )
        }
    }

    class Factory(
        private val repository: FoodScannerRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MealReviewViewModel(repository) as T
        }
    }

    private companion object {
        const val MAX_INGREDIENT_GRAMS = 1500
    }
}
