package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.remote.RemoteConfigManager
import com.regionalfoodscanner.app.data.remote.SupportedThinkingLevel
import org.junit.Assert.assertEquals
import org.junit.Test

class RemoteConfigLogicTest {

    @Test
    fun sanitizeConfig_fallsBackToDefaultsOnBlankValuesAndInvalidThinkingLevels() {
        // Arrange
        val defaults = RemoteConfigManager.defaultConfig()

        // Act
        val sanitized = RemoteConfigManager.sanitizeConfig(
            flashModelName = "   ",
            flashLiteModelName = "",
            detectIngredientsPrompt = null,
            scoreMealPrompt = "   ",
            dailyScanQuotaCap = 0,
            stepOneThinkingRaw = "MINIMAL",
            stepThreeThinkingRaw = "1024",
        )

        // Assert
        assertEquals(defaults.flashModelName, sanitized.flashModelName)
        assertEquals(defaults.flashLiteModelName, sanitized.flashLiteModelName)
        assertEquals(defaults.detectIngredientsPrompt, sanitized.detectIngredientsPrompt)
        assertEquals(defaults.scoreMealPrompt, sanitized.scoreMealPrompt)
        assertEquals(RemoteConfigManager.MIN_DAILY_QUOTA, sanitized.dailyScanQuotaCap)
        assertEquals(SupportedThinkingLevel.LOW, sanitized.stepOneThinkingLevel)
        assertEquals(SupportedThinkingLevel.LOW, sanitized.stepThreeThinkingLevel)
    }

    @Test
    fun sanitizeConfig_clampsQuotaAndAcceptsValidThinkingLevels() {
        // Act
        val sanitized = RemoteConfigManager.sanitizeConfig(
            flashModelName = "gemini-2.5-flash",
            flashLiteModelName = "gemini-3.5-flash-lite",
            detectIngredientsPrompt = "Custom Step 1",
            scoreMealPrompt = "Custom Step 3",
            dailyScanQuotaCap = 999,
            stepOneThinkingRaw = "medium",
            stepThreeThinkingRaw = "HIGH",
        )

        // Assert
        assertEquals(RemoteConfigManager.MAX_DAILY_QUOTA, sanitized.dailyScanQuotaCap)
        assertEquals(SupportedThinkingLevel.MEDIUM, sanitized.stepOneThinkingLevel)
        assertEquals(SupportedThinkingLevel.HIGH, sanitized.stepThreeThinkingLevel)
        assertEquals("Custom Step 1", sanitized.detectIngredientsPrompt)
        assertEquals("Custom Step 3", sanitized.scoreMealPrompt)
    }
}
