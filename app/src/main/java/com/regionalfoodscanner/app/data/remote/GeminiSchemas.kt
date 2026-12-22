package com.regionalfoodscanner.app.data.remote

import com.google.firebase.ai.type.Schema

/**
 * Strict OpenAPI-subset JSON schemas passed to Firebase AI Logic so responses
 * map cleanly onto `@Serializable` Kotlin data classes with zero prose parsing.
 */
object GeminiSchemas {

    /**
     * Schema for Step 1 (Gemini Flash multimodal -> DetectIngredientsResponse).
     */
    val detectIngredientsSchema: Schema = Schema.obj(
        properties = mapOf(
            "mealName" to Schema.string(
                description = "Short human-readable name for the meal, e.g. Dal Tadka & Phulka.",
            ),
            "cuisineTag" to Schema.string(
                description = "Regional cuisine style, e.g. North Indian, South Indian, Everyday.",
            ),
            "ingredients" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(
                            description = "Specific ingredient or dish component name.",
                        ),
                        "estimatedGrams" to Schema.integer(
                            description = "Estimated cooked weight in grams (positive integer).",
                        ),
                        "isHiddenEstimate" to Schema.boolean(
                            description = "True for inferred ghee, tadka oil, butter, or hidden gravy fat.",
                        ),
                        "confidence" to Schema.double(
                            description = "Detection confidence between 0.0 and 1.0.",
                        ),
                        "notes" to Schema.string(
                            description = "Optional short note such as 'estimated tempering ghee'.",
                            nullable = true,
                        ),
                    ),
                    optionalProperties = listOf("notes"),
                ),
                description = "List of detected visible items and inferred hidden cooking fats.",
            ),
        ),
    )

    /**
     * Schema for Step 3 (Gemini Flash-Lite text-only -> MealScoreResponse).
     */
    val mealScoreSchema: Schema = Schema.obj(
        properties = mapOf(
            "calories" to Schema.integer(
                description = "Total estimated kilocalories for the confirmed ingredient list.",
            ),
            "proteinGrams" to Schema.double(
                description = "Total protein in grams.",
            ),
            "carbsGrams" to Schema.double(
                description = "Total carbohydrates in grams.",
            ),
            "fatsGrams" to Schema.double(
                description = "Total fats in grams.",
            ),
            "fiberGrams" to Schema.double(
                description = "Total dietary fiber in grams.",
            ),
            "goalScore" to Schema.double(
                description = "Goal alignment score strictly between 1.0 and 5.0.",
            ),
            "actionableTip" to Schema.string(
                description = "Exactly one concise, practical improvement tip for the user's goal.",
            ),
        ),
    )
}
