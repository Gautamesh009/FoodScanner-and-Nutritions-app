package com.regionalfoodscanner.app.ui.mock

import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.LoggedMealRecord
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.ui.history.HistoryTab
import com.regionalfoodscanner.app.ui.history.MealHistoryUiState

/**
 * Realistic Indian home-cooked mock fixtures for Meal History & Offline Recipe Balancer previews.
 */
object MockMealHistoryData {

    val sampleMeals: List<LoggedMealRecord> = listOf(
        LoggedMealRecord(
            id = 1L,
            mealName = "Moong Dal Chilla & Mint Chutney",
            cuisineTag = "North Indian",
            timestampEpochMs = 1_766_978_400_000L,
            userGoal = UserGoal.FAT_LOSS,
            calories = 310,
            proteinGrams = 20.5,
            carbsGrams = 34.0,
            fatsGrams = 9.0,
            fiberGrams = 8.0,
            goalScore = 4.4,
            actionableTip = "Great protein-to-calorie start; add 50g hung curd for extra satiety.",
            source = MealSource.CLOUD_FLASH_LITE,
            ingredients = listOf(
                ConfirmedIngredient("m1_1", "Moong Dal Chilla (2 pcs)", 150),
                ConfirmedIngredient("m1_2", "Mint Coriander Chutney", 30),
                ConfirmedIngredient("m1_3", "Pan Ghee", 5, isHiddenEstimate = true, wasUserEdited = true),
            ),
        ),
        LoggedMealRecord(
            id = 2L,
            mealName = "Dal Tadka, 2 Phulka & Paneer Bhurji",
            cuisineTag = "North Indian Home-Cooked",
            timestampEpochMs = 1_766_996_400_000L,
            userGoal = UserGoal.FAT_LOSS,
            calories = 545,
            proteinGrams = 29.5,
            carbsGrams = 54.0,
            fatsGrams = 22.0,
            fiberGrams = 9.5,
            goalScore = 4.1,
            actionableTip = "Halving the tempering ghee trims ~55 kcal while keeping protein steady.",
            source = MealSource.REPEAT_CACHE,
            ingredients = listOf(
                ConfirmedIngredient("m2_1", "Yellow Dal Tadka", 180),
                ConfirmedIngredient("m2_2", "Whole Wheat Phulka (2 pcs)", 70),
                ConfirmedIngredient("m2_3", "Paneer Bhurji", 100),
                ConfirmedIngredient("m2_4", "Tempering Ghee / Oil", 12, isHiddenEstimate = true),
            ),
        ),
    )

    val sampleRecipes: List<RecipeSuggestion> = listOf(
        RecipeSuggestion(
            id = 10L,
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
            id = 11L,
            name = "Sprouts & Paneer Chaat Bowl",
            cuisineTag = "Indian Street-Light",
            calories = 290,
            proteinGrams = 22.0,
            carbsGrams = 24.0,
            fatsGrams = 11.0,
            fiberGrams = 8.0,
            prepMinutes = 10,
            isVegetarian = true,
            keyIngredients = listOf("Boiled Moong Sprouts", "Low-Fat Paneer", "Onion", "Lemon"),
        ),
        RecipeSuggestion(
            id = 12L,
            name = "Grilled Chicken Tikka Salad Bowl",
            cuisineTag = "North Indian",
            calories = 340,
            proteinGrams = 38.0,
            carbsGrams = 14.0,
            fatsGrams = 13.0,
            fiberGrams = 4.5,
            prepMinutes = 20,
            isVegetarian = false,
            keyIngredients = listOf("Chicken Breast", "Hung Curd Marinade", "Cucumber", "Mint Chutney"),
        ),
    )

    fun mealsTabState(): MealHistoryUiState = MealHistoryUiState(
        dailySummary = MockMealReviewData.sampleDailySummary,
        todayMeals = sampleMeals,
        filteredRecipes = sampleRecipes,
        totalRecipeCount = sampleRecipes.size,
        expandedMealId = sampleMeals.last().id,
        selectedTab = HistoryTab.TODAY_MEALS,
    )

    fun recipesTabState(): MealHistoryUiState = mealsTabState().copy(
        selectedTab = HistoryTab.RECIPE_BALANCER,
        preferVegetarian = true,
        onlyWithinCeilings = true,
        filteredRecipes = sampleRecipes.filter { it.isVegetarian },
    )

    fun emptyDayState(): MealHistoryUiState = MealHistoryUiState(
        dailySummary = MockMealReviewData.sampleDailySummary.copy(
            caloriesConsumed = 0,
            proteinConsumed = 0.0,
            carbsConsumed = 0.0,
            fatsConsumed = 0.0,
            fiberConsumed = 0.0,
            mealsLoggedCount = 0,
        ),
        todayMeals = emptyList(),
        filteredRecipes = sampleRecipes,
        totalRecipeCount = sampleRecipes.size,
        selectedTab = HistoryTab.TODAY_MEALS,
    )
}
