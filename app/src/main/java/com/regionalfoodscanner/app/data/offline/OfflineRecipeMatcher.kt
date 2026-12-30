package com.regionalfoodscanner.app.data.offline

import com.regionalfoodscanner.app.data.local.entity.OfflineRecipeEntity
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.UserGoal

/**
 * Pure-Kotlin offline recipe matcher that guarantees suggested meals fit
 * BOTH remaining daily calories AND remaining daily protein ceilings.
 */
object OfflineRecipeMatcher {

    fun matchWithinCeilings(
        catalog: List<OfflineRecipeEntity>,
        remainingCalories: Int,
        remainingProteinGrams: Double,
        goal: UserGoal,
        vegetarianOnly: Boolean = false,
        limit: Int = 3,
    ): List<RecipeSuggestion> {
        if (remainingCalories <= 0 || remainingProteinGrams <= 0.0 || limit <= 0) {
            return emptyList()
        }

        return catalog
            .asSequence()
            .filter { recipe -> !vegetarianOnly || recipe.isVegetarian }
            .filter { recipe ->
                recipe.calories <= remainingCalories &&
                    recipe.proteinGrams <= remainingProteinGrams
            }
            .sortedByDescending { recipe -> rankScore(recipe, goal) }
            .take(limit)
            .map { it.toSuggestion() }
            .toList()
    }

    /**
     * Pure filter/rank helper used by the Offline Recipe Balancer browser.
     */
    fun filterSuggestions(
        catalog: List<RecipeSuggestion>,
        remainingCalories: Int,
        remainingProteinGrams: Double,
        vegetarianOnly: Boolean,
        onlyWithinCeilings: Boolean,
    ): List<RecipeSuggestion> {
        return catalog
            .asSequence()
            .filter { recipe -> !vegetarianOnly || recipe.isVegetarian }
            .filter { recipe ->
                !onlyWithinCeilings ||
                    recipe.fitsWithinCeilings(remainingCalories, remainingProteinGrams)
            }
            .sortedByDescending { recipe ->
                val safeCalories = recipe.calories.coerceAtLeast(1).toDouble()
                (recipe.proteinGrams * 4.0) / safeCalories
            }
            .toList()
    }

    private fun rankScore(recipe: OfflineRecipeEntity, goal: UserGoal): Double {
        val safeCalories = recipe.calories.coerceAtLeast(1).toDouble()
        val proteinDensity = (recipe.proteinGrams * 4.0) / safeCalories
        val goalBonus = if (recipe.goalTagsCsv.contains(goal.name)) 0.25 else 0.0

        return when (goal) {
            UserGoal.FAT_LOSS -> (proteinDensity * 1.4) + (recipe.fiberGrams * 0.03) + goalBonus
            UserGoal.MUSCLE_GAIN -> (recipe.proteinGrams * 0.04) + (proteinDensity * 0.8) + goalBonus
            UserGoal.MAINTENANCE -> (proteinDensity * 0.9) + (recipe.fiberGrams * 0.04) + goalBonus
        }
    }

    fun OfflineRecipeEntity.toSuggestion(): RecipeSuggestion = RecipeSuggestion(
        id = id,
        name = name,
        cuisineTag = cuisineTag,
        calories = calories,
        proteinGrams = proteinGrams,
        carbsGrams = carbsGrams,
        fatsGrams = fatsGrams,
        fiberGrams = fiberGrams,
        prepMinutes = prepMinutes,
        isVegetarian = isVegetarian,
        keyIngredients = keyIngredientsCsv
            .split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() },
    )
}
