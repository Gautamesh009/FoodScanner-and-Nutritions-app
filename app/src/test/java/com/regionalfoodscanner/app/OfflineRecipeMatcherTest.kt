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
}
