package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.DetectedIngredient
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.model.toCacheSignature
import com.regionalfoodscanner.app.data.remote.GeminiFoodAnalyzer
import com.regionalfoodscanner.app.data.remote.SupportedThinkingLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionModelsTest {

    private val json = GeminiFoodAnalyzer.defaultJson

    @Test
    fun detectIngredientsResponse_roundTripsStrictJson() {
        // Arrange
        val original = DetectIngredientsResponse(
            mealName = "Dal Tadka & Roti",
            cuisineTag = "North Indian",
            ingredients = listOf(
                DetectedIngredient("Yellow Dal", 180, isHiddenEstimate = false, confidence = 0.94),
                DetectedIngredient("Tadka Ghee", 10, isHiddenEstimate = true, confidence = 0.72, notes = "sheen"),
            ),
        )

        // Act
        val encoded = json.encodeToString(original)
        val decoded = json.decodeFromString<DetectIngredientsResponse>(encoded)

        // Assert
        assertEquals(original, decoded)
        assertTrue(decoded.ingredients[1].isHiddenEstimate)
    }

    @Test
    fun mealScoreResponse_decodesIgnoringUnknownKeys() {
        // Arrange
        val raw = """
            {
              "calories": 520,
              "proteinGrams": 28.5,
              "carbsGrams": 56.0,
              "fatsGrams": 19.0,
              "fiberGrams": 8.0,
              "goalScore": 4.2,
              "actionableTip": "Use 1 tsp ghee instead of 2 tsp to trim ~45 kcal.",
              "extraField": "ignored"
            }
        """.trimIndent()

        // Act
        val decoded = json.decodeFromString<MealScoreResponse>(raw)

        // Assert
        assertEquals(520, decoded.calories)
        assertEquals(28.5, decoded.proteinGrams, 0.001)
        assertEquals(4.2, decoded.goalScore, 0.001)
    }

    @Test
    fun cacheSignature_isOrderIndependentAndRoundsToFiveGrams() {
        // Arrange
        val mealA = listOf(
            ConfirmedIngredient("1", "Phulka", 62),
            ConfirmedIngredient("2", "Dal Tadka", 178),
        )
        val mealB = listOf(
            ConfirmedIngredient("3", "dal tadka", 180),
            ConfirmedIngredient("4", "phulka ", 60),
        )

        // Act & Assert
        assertEquals(mealA.toCacheSignature(), mealB.toCacheSignature())
    }

    @Test
    fun supportedThinkingLevel_rejectsMinimalAndLegacyValues() {
        // Act & Assert
        assertEquals(SupportedThinkingLevel.LOW, SupportedThinkingLevel.parseOrDefault("MINIMAL"))
        assertEquals(SupportedThinkingLevel.MEDIUM, SupportedThinkingLevel.parseOrDefault("medium"))
        assertEquals(SupportedThinkingLevel.HIGH, SupportedThinkingLevel.parseOrDefault("HIGH"))
        assertEquals(SupportedThinkingLevel.LOW, SupportedThinkingLevel.parseOrDefault("1024"))
    }

    @Test
    fun userGoal_serializesExactEnumNames() {
        // Act & Assert
        assertEquals("\"FAT_LOSS\"", json.encodeToString(UserGoal.FAT_LOSS))
        assertEquals("\"MUSCLE_GAIN\"", json.encodeToString(UserGoal.MUSCLE_GAIN))
        assertEquals("\"MAINTENANCE\"", json.encodeToString(UserGoal.MAINTENANCE))
    }
}
