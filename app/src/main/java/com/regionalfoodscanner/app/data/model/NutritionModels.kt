package com.regionalfoodscanner.app.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Primary nutrition goal that drives Gemini Flash-Lite scoring (Step 3)
 * and offline recipe ranking.
 */
@Serializable
enum class UserGoal(
    val displayName: String,
    val defaultCalories: Int,
    val defaultProteinGrams: Double,
    val defaultCarbsGrams: Double,
    val defaultFatsGrams: Double,
    val defaultFiberGrams: Double,
) {
    @SerialName("FAT_LOSS")
    FAT_LOSS(
        displayName = "Fat Loss",
        defaultCalories = 1800,
        defaultProteinGrams = 130.0,
        defaultCarbsGrams = 165.0,
        defaultFatsGrams = 55.0,
        defaultFiberGrams = 30.0,
    ),

    @SerialName("MUSCLE_GAIN")
    MUSCLE_GAIN(
        displayName = "Muscle Gain",
        defaultCalories = 2600,
        defaultProteinGrams = 165.0,
        defaultCarbsGrams = 310.0,
        defaultFatsGrams = 75.0,
        defaultFiberGrams = 35.0,
    ),

    @SerialName("MAINTENANCE")
    MAINTENANCE(
        displayName = "Maintenance",
        defaultCalories = 2200,
        defaultProteinGrams = 140.0,
        defaultCarbsGrams = 240.0,
        defaultFatsGrams = 70.0,
        defaultFiberGrams = 32.0,
    ),
}

/**
 * Single ingredient detected by Gemini Flash (Step 1: Photo -> Ingredients).
 */
@Serializable
data class DetectedIngredient(
    @SerialName("name")
    val name: String,
    @SerialName("estimatedGrams")
    val estimatedGrams: Int,
    @SerialName("isHiddenEstimate")
    val isHiddenEstimate: Boolean = false,
    @SerialName("confidence")
    val confidence: Double = 0.85,
    @SerialName("notes")
    val notes: String? = null,
)

/**
 * Strict JSON payload returned by Gemini Flash (Step 1).
 */
@Serializable
data class DetectIngredientsResponse(
    @SerialName("mealName")
    val mealName: String,
    @SerialName("cuisineTag")
    val cuisineTag: String = "Indian Home-Cooked",
    @SerialName("ingredients")
    val ingredients: List<DetectedIngredient>,
)

/**
 * Human-verified ingredient edited locally during Step 2 (zero cloud calls).
 */
@Serializable
data class ConfirmedIngredient(
    @SerialName("id")
    val id: String,
    @SerialName("name")
    val name: String,
    @SerialName("grams")
    val grams: Int,
    @SerialName("isHiddenEstimate")
    val isHiddenEstimate: Boolean = false,
    @SerialName("wasUserEdited")
    val wasUserEdited: Boolean = false,
)

/**
 * Strict JSON payload returned by Gemini Flash-Lite (Step 3: Text-only).
 */
@Serializable
data class MealScoreResponse(
    @SerialName("calories")
    val calories: Int,
    @SerialName("proteinGrams")
    val proteinGrams: Double,
    @SerialName("carbsGrams")
    val carbsGrams: Double,
    @SerialName("fatsGrams")
    val fatsGrams: Double,
    @SerialName("fiberGrams")
    val fiberGrams: Double,
    @SerialName("goalScore")
    val goalScore: Double,
    @SerialName("actionableTip")
    val actionableTip: String,
)
