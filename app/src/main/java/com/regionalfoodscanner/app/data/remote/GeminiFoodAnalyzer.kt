package com.regionalfoodscanner.app.data.remote

import android.graphics.BitmapFactory
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.UserGoal
import kotlinx.serialization.json.Json

/**
 * Enforces the Two-Tier AI Model Strategy through Firebase AI Logic:
 * - Step 1: Gemini Flash (multimodal) for initial photo -> ingredients + hidden fats.
 * - Step 3: Gemini Flash-Lite (text-only) for confirmed ingredients -> macros + score + 1 tip.
 *
 * Uses only validated ThinkingLevel (LOW, MEDIUM, HIGH) and strict JSON schemas.
 */
class GeminiFoodAnalyzer(
    private val remoteConfigManager: RemoteConfigManager,
    private val json: Json = defaultJson,
) {

    /**
     * Step 1: Multimodal call on compressed JPEG bytes (<= 1024px wide, ~80% JPEG).
     */
    suspend fun detectIngredients(compressedJpeg: ByteArray): Result<DetectIngredientsResponse> =
        runCatching {
            require(compressedJpeg.isNotEmpty()) { "Compressed JPEG payload must not be empty." }
            val config = remoteConfigManager.fetchAndActivate()
            val bitmap = BitmapFactory.decodeByteArray(compressedJpeg, 0, compressedJpeg.size)
                ?: error("Compressed JPEG could not be decoded into a Bitmap.")

            val flashModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
                modelName = config.flashModelName,
                generationConfig = generationConfig {
                    responseMimeType = JSON_MIME_TYPE
                    responseSchema = GeminiSchemas.detectIngredientsSchema
                    thinkingConfig = thinkingConfig {
                        thinkingLevel = config.stepOneThinkingLevel.sdkLevel
                    }
                },
            )

            val promptContent = content {
                image(bitmap)
                text(config.detectIngredientsPrompt)
            }

            try {
                val response = flashModel.generateContent(promptContent)
                val rawJson = response.text
                    ?: error("Gemini Flash returned an empty ingredient payload.")
                json.decodeFromString<DetectIngredientsResponse>(rawJson)
            } finally {
                bitmap.recycle()
            }
        }

    /**
     * Step 3: Text-only call on human-confirmed ingredients (zero image tokens).
     */
    suspend fun scoreConfirmedMeal(
        mealName: String,
        ingredients: List<ConfirmedIngredient>,
        userGoal: UserGoal,
        remainingCalories: Int,
        remainingProteinGrams: Double,
    ): Result<MealScoreResponse> = runCatching {
        require(ingredients.isNotEmpty()) { "At least one confirmed ingredient is required." }

        val config = remoteConfigManager.currentConfig()
        val flashLiteModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = config.flashLiteModelName,
            generationConfig = generationConfig {
                responseMimeType = JSON_MIME_TYPE
                responseSchema = GeminiSchemas.mealScoreSchema
                thinkingConfig = thinkingConfig {
                    thinkingLevel = config.stepThreeThinkingLevel.sdkLevel
                }
            },
        )

        val structuredPrompt = buildScorePrompt(
            instruction = config.scoreMealPrompt,
            mealName = mealName,
            ingredients = ingredients,
            userGoal = userGoal,
            remainingCalories = remainingCalories,
            remainingProteinGrams = remainingProteinGrams,
        )

        val response = flashLiteModel.generateContent(structuredPrompt)
        val rawJson = response.text
            ?: error("Gemini Flash-Lite returned an empty meal score payload.")
        val parsed = json.decodeFromString<MealScoreResponse>(rawJson)
        parsed.copy(goalScore = parsed.goalScore.coerceIn(1.0, 5.0))
    }

    private fun buildScorePrompt(
        instruction: String,
        mealName: String,
        ingredients: List<ConfirmedIngredient>,
        userGoal: UserGoal,
        remainingCalories: Int,
        remainingProteinGrams: Double,
    ): String {
        val ingredientLines = ingredients.joinToString(separator = "\n") { item ->
            val hiddenTag = if (item.isHiddenEstimate) " [hidden cooking fat]" else ""
            "- ${item.name}: ${item.grams}g$hiddenTag"
        }
        return buildString {
            appendLine(instruction)
            appendLine()
            appendLine("Meal: $mealName")
            appendLine("Goal: ${userGoal.name}")
            appendLine("Remaining daily budget before meal: $remainingCalories kcal, ${remainingProteinGrams.toInt()}g protein")
            appendLine("Confirmed ingredients:")
            append(ingredientLines)
        }
    }

    companion object {
        private const val JSON_MIME_TYPE = "application/json"

        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            isLenient = false
            explicitNulls = false
        }
    }
}
