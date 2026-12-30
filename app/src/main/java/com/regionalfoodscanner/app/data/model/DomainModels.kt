package com.regionalfoodscanner.app.data.model

/**
 * Tracks whether a meal score came from the cloud model, repeat-meal cache,
 * or the offline fallback estimator.
 */
enum class MealSource(val label: String) {
    CLOUD_FLASH_LITE("Cloud Flash-Lite"),
    REPEAT_CACHE("Repeat-Meal Cache (0 tokens)"),
    OFFLINE_ESTIMATE("Offline Estimate"),
}

/**
 * User's configured daily calorie and macro ceilings.
 */
data class MacroTargets(
    val goal: UserGoal = UserGoal.FAT_LOSS,
    val calories: Int = goal.defaultCalories,
    val proteinGrams: Double = goal.defaultProteinGrams,
    val carbsGrams: Double = goal.defaultCarbsGrams,
    val fatsGrams: Double = goal.defaultFatsGrams,
    val fiberGrams: Double = goal.defaultFiberGrams,
)

/**
 * Aggregated RoomDB totals for the current day alongside remaining ceilings.
 */
data class DailyMacroSummary(
    val epochDay: Long,
    val targets: MacroTargets,
    val caloriesConsumed: Int,
    val proteinConsumed: Double,
    val carbsConsumed: Double,
    val fatsConsumed: Double,
    val fiberConsumed: Double,
    val mealsLoggedCount: Int,
) {
    val caloriesRemaining: Int
        get() = (targets.calories - caloriesConsumed).coerceAtLeast(0)

    val proteinRemaining: Double
        get() = (targets.proteinGrams - proteinConsumed).coerceAtLeast(0.0)

    val calorieProgress: Float
        get() = if (targets.calories <= 0) 0f else {
            (caloriesConsumed.toFloat() / targets.calories).coerceIn(0f, 1f)
        }

    val proteinProgress: Float
        get() = if (targets.proteinGrams <= 0.0) 0f else {
            (proteinConsumed / targets.proteinGrams).toFloat().coerceIn(0f, 1f)
        }
}

/**
 * Offline recipe recommendation that fits both remaining calorie and protein ceilings.
 */
data class RecipeSuggestion(
    val id: Long,
    val name: String,
    val cuisineTag: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatsGrams: Double,
    val fiberGrams: Double,
    val prepMinutes: Int,
    val isVegetarian: Boolean,
    val keyIngredients: List<String>,
) {
    fun fitsWithinCeilings(
        remainingCalories: Int,
        remainingProteinGrams: Double,
    ): Boolean = calories <= remainingCalories && proteinGrams <= remainingProteinGrams
}

/**
 * Logged meal with its verified ingredients for Today's Meal History display.
 */
data class LoggedMealRecord(
    val id: Long,
    val mealName: String,
    val cuisineTag: String,
    val timestampEpochMs: Long,
    val userGoal: UserGoal,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatsGrams: Double,
    val fiberGrams: Double,
    val goalScore: Double,
    val actionableTip: String,
    val source: MealSource,
    val ingredients: List<ConfirmedIngredient>,
)

/**
 * Single calendar day point rendered in the 7-day Compose Canvas chart.
 */
data class DayTrendPoint(
    val epochDay: Long,
    val dayLabel: String,
    val caloriesConsumed: Int,
    val proteinConsumed: Double,
    val avgGoalScore: Double,
    val mealsLoggedCount: Int,
)

/**
 * Aggregated 7-day offline nutrition metrics calculated from RoomDB.
 */
data class WeeklyInsightsSummary(
    val targets: MacroTargets = MacroTargets(),
    val days: List<DayTrendPoint> = emptyList(),
    val avgCalories: Int = 0,
    val avgProteinGrams: Double = 0.0,
    val avgGoalScore: Double = 0.0,
    val daysWithinCalorieTarget: Int = 0,
    val daysMeetingProteinTarget: Int = 0,
    val activeStreakDays: Int = 0,
    val totalMealsLogged: Int = 0,
)

/**
 * Snapshot of the user's daily scan quota from Firestore.
 */
data class ScanQuotaStatus(
    val usedToday: Int,
    val dailyCap: Int,
) {
    val remaining: Int get() = (dailyCap - usedToday).coerceAtLeast(0)
    val isExhausted: Boolean get() = usedToday >= dailyCap
}

/**
 * Builds a deterministic cache signature for repeat home-cooked meals by
 * sorting ingredient names and rounding weights to the nearest 5 grams.
 */
fun List<ConfirmedIngredient>.toCacheSignature(): String {
    return this
        .filter { it.grams > 0 }
        .sortedBy { it.name.trim().lowercase() }
        .joinToString(separator = "|") { ingredient ->
            val rounded = ((ingredient.grams + 2) / 5) * 5
            "${ingredient.name.trim().lowercase()}:${rounded}g"
        }
}
