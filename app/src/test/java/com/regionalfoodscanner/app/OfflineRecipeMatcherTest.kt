package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.local.OfflineRecipeSeedData
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.offline.OfflineRecipeMatcher
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineRecipeMatcherTest {

    @Test
    fun matchWithinCeilings_neverExceedsRemainingCaloriesOrProtein() {
        // Arrange
        val remainingCalories = 280
        val remainingProtein = 20.0

        // Act
        val suggestions = OfflineRecipeMatcher.matchWithinCeilings(
            catalog = OfflineRecipeSeedData.recipes,
            remainingCalories = remainingCalories,
            remainingProteinGrams = remainingProtein,
            goal = UserGoal.FAT_LOSS,
            limit = 5,
        )

        // Assert
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.all { it.calories <= remainingCalories })
        assertTrue(suggestions.all { it.proteinGrams <= remainingProtein })
    }

    @Test
    fun matchWithinCeilings_vegetarianFilterExcludesNonVegMeals() {
        // Act
        val suggestions = OfflineRecipeMatcher.matchWithinCeilings(
            catalog = OfflineRecipeSeedData.recipes,
            remainingCalories = 600,
            remainingProteinGrams = 50.0,
            goal = UserGoal.MUSCLE_GAIN,
            vegetarianOnly = true,
            limit = 10,
        )

        // Assert
        assertTrue(suggestions.isNotEmpty())
        assertTrue(suggestions.all { it.isVegetarian })
    }

    @Test
    fun matchWithinCeilings_returnsEmptyWhenBudgetExhausted() {
        // Act
        val suggestions = OfflineRecipeMatcher.matchWithinCeilings(
            catalog = OfflineRecipeSeedData.recipes,
            remainingCalories = 0,
            remainingProteinGrams = 20.0,
            goal = UserGoal.FAT_LOSS,
        )

        // Assert
        assertTrue(suggestions.isEmpty())
    }

    @Test
    fun filterSuggestions_togglesBothCeilingAndVegetarianFilters() {
        // Arrange
        val catalog = listOf(
            com.regionalfoodscanner.app.data.model.RecipeSuggestion(
                id = 1, name = "Light Veg", cuisineTag = "Indian",
                calories = 200, proteinGrams = 16.0, carbsGrams = 20.0,
                fatsGrams = 5.0, fiberGrams = 5.0, prepMinutes = 5,
                isVegetarian = true, keyIngredients = listOf("Curd"),
            ),
            com.regionalfoodscanner.app.data.model.RecipeSuggestion(
                id = 2, name = "Heavy Veg", cuisineTag = "Indian",
                calories = 500, proteinGrams = 30.0, carbsGrams = 50.0,
                fatsGrams = 15.0, fiberGrams = 7.0, prepMinutes = 20,
                isVegetarian = true, keyIngredients = listOf("Paneer"),
            ),
            com.regionalfoodscanner.app.data.model.RecipeSuggestion(
                id = 3, name = "Light Non-Veg", cuisineTag = "Indian",
                calories = 220, proteinGrams = 20.0, carbsGrams = 10.0,
                fatsGrams = 6.0, fiberGrams = 2.0, prepMinutes = 10,
                isVegetarian = false, keyIngredients = listOf("Egg Whites"),
            ),
        )

        // Act
        val vegWithinBudget = OfflineRecipeMatcher.filterSuggestions(
            catalog = catalog,
            remainingCalories = 250,
            remainingProteinGrams = 22.0,
            vegetarianOnly = true,
            onlyWithinCeilings = true,
        )
        val allVeg = OfflineRecipeMatcher.filterSuggestions(
            catalog = catalog,
            remainingCalories = 250,
            remainingProteinGrams = 22.0,
            vegetarianOnly = true,
            onlyWithinCeilings = false,
        )

        // Assert
        assertTrue(vegWithinBudget.size == 1 && vegWithinBudget.first().name == "Light Veg")
        assertTrue(allVeg.size == 2 && allVeg.all { it.isVegetarian })
    }
}
