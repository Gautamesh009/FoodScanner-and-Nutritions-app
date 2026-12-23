package com.regionalfoodscanner.app.ui.mock

import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.DetectedIngredient
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.ui.review.MealReviewUiState
import java.time.LocalDate

/**
 * Realistic Indian home-cooked mock fixtures used in Compose `@Preview`s
 * and offline demo mode.
 */
object MockMealReviewData {

    val sampleDetectedResponse = DetectIngredientsResponse(
        mealName = "Dal Tadka, Phulka & Paneer Bhurji",
        cuisineTag = "North Indian Home-Cooked",
        ingredients = listOf(
            DetectedIngredient(
                name = "Yellow Dal Tadka",
                estimatedGrams = 180,
                isHiddenEstimate = false,
                confidence = 0.94,
            ),
            DetectedIngredient(
                name = "Whole Wheat Phulka (2 pcs)",
                estimatedGrams = 70,
                isHiddenEstimate = false,
                confidence = 0.92,
            ),
            DetectedIngredient(
                name = "Paneer Bhurji",
                estimatedGrams = 100,
                isHiddenEstimate = false,
                confidence = 0.89,
            ),
            DetectedIngredient(
                name = "Tempering Ghee / Oil",
                estimatedGrams = 12,
                isHiddenEstimate = true,
                confidence = 0.71,
                notes = "Inferred from sheen on dal & bhurji",
            ),
        ),
    )

    val sampleConfirmedIngredients: List<ConfirmedIngredient> =
        sampleDetectedResponse.ingredients.mapIndexed { index, item ->
            ConfirmedIngredient(
                id = "ing_$index",
                name = item.name,
                grams = item.estimatedGrams,
                isHiddenEstimate = item.isHiddenEstimate,
                wasUserEdited = false,
            )
        }

    val sampleDailySummary = DailyMacroSummary(
        epochDay = LocalDate.now().toEpochDay(),
        targets = MacroTargets(goal = UserGoal.FAT_LOSS),
        caloriesConsumed = 910,
        proteinConsumed = 58.0,
        carbsConsumed = 92.0,
        fatsConsumed = 30.0,
        fiberConsumed = 14.0,
        mealsLoggedCount = 2,
    )

    val sampleScore = MealScoreResponse(
        calories = 545,
        proteinGrams = 29.5,
        carbsGrams = 54.0,
        fatsGrams = 22.0,
        fiberGrams = 9.5,
        goalScore = 4.1,
        actionableTip = "Swap half the paneer tadka ghee for roasted jeera and lemon to trim ~55 kcal without losing protein.",
    )

    val sampleSuggestions = listOf(
        RecipeSuggestion(
            id = 1L,
            name = "Greek Curd & Roasted Chana Bowl",
            cuisineTag = "Indian Quick Snack",
            calories = 195,
            proteinGrams = 16.0,
            carbsGrams = 20.0,
            fatsGrams = 5.0,
            fiberGrams = 5.5,
            prepMinutes = 5,
            isVegetarian = true,
            keyIngredients = listOf("Hung Curd", "Roasted Chana", "Cucumber", "Mint"),
        ),
        RecipeSuggestion(
            id = 2L,
            name = "Moong Dal Chilla (2 pcs)",
            cuisineTag = "North Indian",
            calories = 260,
            proteinGrams = 18.0,
            carbsGrams = 30.0,
            fatsGrams = 7.0,
            fiberGrams = 7.5,
            prepMinutes = 15,
            isVegetarian = true,
            keyIngredients = listOf("Yellow Moong Dal", "Ginger", "Green Chilli", "Coriander"),
        ),
    )

    fun reviewingState(): MealReviewUiState = MealReviewUiState(
        mealName = sampleDetectedResponse.mealName,
        cuisineTag = sampleDetectedResponse.cuisineTag,
        selectedGoal = UserGoal.FAT_LOSS,
        ingredients = sampleConfirmedIngredients,
        dailySummary = sampleDailySummary,
        quotaStatus = ScanQuotaStatus(usedToday = 2, dailyCap = 12),
        offlineSuggestions = sampleSuggestions,
        isAnalyzingPhoto = false,
        isSubmittingScore = false,
    )

    fun ratedState(): MealReviewUiState = reviewingState().copy(
        dailySummary = sampleDailySummary.copy(
            caloriesConsumed = sampleDailySummary.caloriesConsumed + sampleScore.calories,
            proteinConsumed = sampleDailySummary.proteinConsumed + sampleScore.proteinGrams,
            carbsConsumed = sampleDailySummary.carbsConsumed + sampleScore.carbsGrams,
            fatsConsumed = sampleDailySummary.fatsConsumed + sampleScore.fatsGrams,
            fiberConsumed = sampleDailySummary.fiberConsumed + sampleScore.fiberGrams,
            mealsLoggedCount = sampleDailySummary.mealsLoggedCount + 1,
        ),
        scoreResult = sampleScore,
        scoreSource = MealSource.CLOUD_FLASH_LITE,
    )

    fun submittingState(): MealReviewUiState = reviewingState().copy(
        isSubmittingScore = true,
    )

    fun emptyState(): MealReviewUiState = MealReviewUiState(
        selectedGoal = UserGoal.FAT_LOSS,
        dailySummary = sampleDailySummary,
        quotaStatus = ScanQuotaStatus(usedToday = 2, dailyCap = 12),
        offlineSuggestions = sampleSuggestions,
    )
}
