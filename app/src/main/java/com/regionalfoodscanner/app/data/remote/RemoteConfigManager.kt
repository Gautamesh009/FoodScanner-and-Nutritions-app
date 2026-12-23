package com.regionalfoodscanner.app.data.remote

import com.google.firebase.Firebase
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.remoteconfig.remoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.tasks.await

/**
 * Strictly restricts thinking levels to the supported contract (LOW, MEDIUM, HIGH).
 * Never emits MINIMAL or legacy thinkingBudget values.
 */
enum class SupportedThinkingLevel(val sdkLevel: ThinkingLevel) {
    LOW(ThinkingLevel.LOW),
    MEDIUM(ThinkingLevel.MEDIUM),
    HIGH(ThinkingLevel.HIGH);

    companion object {
        fun parseOrDefault(raw: String?, fallback: SupportedThinkingLevel = LOW): SupportedThinkingLevel {
            val normalized = raw?.trim()?.uppercase() ?: return fallback
            return entries.firstOrNull { it.name == normalized } ?: fallback
        }
    }
}

/**
 * Live configuration loaded from Firebase Remote Config with safe local defaults.
 */
data class RemoteAiConfig(
    val flashModelName: String,
    val flashLiteModelName: String,
    val detectIngredientsPrompt: String,
    val scoreMealPrompt: String,
    val dailyScanQuotaCap: Int,
    val stepOneThinkingLevel: SupportedThinkingLevel,
    val stepThreeThinkingLevel: SupportedThinkingLevel,
)

class RemoteConfigManager {

    private val remoteConfig by lazy { Firebase.remoteConfig }

    @Volatile
    private var cachedConfig: RemoteAiConfig = defaultConfig()

    suspend fun fetchAndActivate(): RemoteAiConfig {
        return runCatching {
            remoteConfig.setConfigSettingsAsync(
                remoteConfigSettings {
                    minimumFetchIntervalInSeconds = DEFAULT_FETCH_INTERVAL_SECONDS
                },
            ).await()
            remoteConfig.setDefaultsAsync(defaultsMap()).await()
            remoteConfig.fetchAndActivate().await()
            readConfig().also { cachedConfig = it }
        }.getOrElse {
            cachedConfig
        }
    }

    fun currentConfig(): RemoteAiConfig = cachedConfig

    private fun readConfig(): RemoteAiConfig {
        return sanitizeConfig(
            flashModelName = remoteConfig.getString(KEY_FLASH_MODEL),
            flashLiteModelName = remoteConfig.getString(KEY_FLASH_LITE_MODEL),
            detectIngredientsPrompt = remoteConfig.getString(KEY_DETECT_PROMPT),
            scoreMealPrompt = remoteConfig.getString(KEY_SCORE_PROMPT),
            dailyScanQuotaCap = remoteConfig.getLong(KEY_DAILY_QUOTA).toInt(),
            stepOneThinkingRaw = remoteConfig.getString(KEY_STEP1_THINKING),
            stepThreeThinkingRaw = remoteConfig.getString(KEY_STEP3_THINKING),
        )
    }

    private fun defaultsMap(): Map<String, Any> {
        val defaults = defaultConfig()
        return mapOf(
            KEY_FLASH_MODEL to defaults.flashModelName,
            KEY_FLASH_LITE_MODEL to defaults.flashLiteModelName,
            KEY_DETECT_PROMPT to defaults.detectIngredientsPrompt,
            KEY_SCORE_PROMPT to defaults.scoreMealPrompt,
            KEY_DAILY_QUOTA to defaults.dailyScanQuotaCap.toLong(),
            KEY_STEP1_THINKING to defaults.stepOneThinkingLevel.name,
            KEY_STEP3_THINKING to defaults.stepThreeThinkingLevel.name,
        )
    }

    companion object {
        const val KEY_FLASH_MODEL = "flash_model_name"
        const val KEY_FLASH_LITE_MODEL = "flash_lite_model_name"
        const val KEY_DETECT_PROMPT = "detect_ingredients_prompt"
        const val KEY_SCORE_PROMPT = "score_meal_prompt"
        const val KEY_DAILY_QUOTA = "daily_scan_quota"
        const val KEY_STEP1_THINKING = "step1_thinking_level"
        const val KEY_STEP3_THINKING = "step3_thinking_level"

        private const val DEFAULT_FETCH_INTERVAL_SECONDS = 3600L
        const val MIN_DAILY_QUOTA = 1
        const val MAX_DAILY_QUOTA = 100

        /**
         * Pure sanitizer so Remote Config guardrails can be unit-tested on the JVM.
         */
        fun sanitizeConfig(
            flashModelName: String?,
            flashLiteModelName: String?,
            detectIngredientsPrompt: String?,
            scoreMealPrompt: String?,
            dailyScanQuotaCap: Int,
            stepOneThinkingRaw: String?,
            stepThreeThinkingRaw: String?,
        ): RemoteAiConfig {
            val defaults = defaultConfig()
            return RemoteAiConfig(
                flashModelName = flashModelName?.takeIf { it.isNotBlank() }
                    ?: defaults.flashModelName,
                flashLiteModelName = flashLiteModelName?.takeIf { it.isNotBlank() }
                    ?: defaults.flashLiteModelName,
                detectIngredientsPrompt = detectIngredientsPrompt?.takeIf { it.isNotBlank() }
                    ?: defaults.detectIngredientsPrompt,
                scoreMealPrompt = scoreMealPrompt?.takeIf { it.isNotBlank() }
                    ?: defaults.scoreMealPrompt,
                dailyScanQuotaCap = dailyScanQuotaCap.coerceIn(MIN_DAILY_QUOTA, MAX_DAILY_QUOTA),
                stepOneThinkingLevel = SupportedThinkingLevel.parseOrDefault(
                    stepOneThinkingRaw,
                    fallback = SupportedThinkingLevel.LOW,
                ),
                stepThreeThinkingLevel = SupportedThinkingLevel.parseOrDefault(
                    stepThreeThinkingRaw,
                    fallback = SupportedThinkingLevel.LOW,
                ),
            )
        }

        fun defaultConfig(): RemoteAiConfig = RemoteAiConfig(
            flashModelName = "gemini-2.5-flash",
            flashLiteModelName = "gemini-3.5-flash-lite",
            detectIngredientsPrompt = """
                Identify every distinct visible food item and likely hidden cooking fat
                (ghee, tadka oil, butter, cream) in this regional/home-cooked meal photo.
                Estimate realistic cooked weights in grams. Mark inferred cooking fats,
                tempering oils, or gravies with isHiddenEstimate = true and brief notes.
                Respond strictly matching the provided JSON schema.
            """.trimIndent(),
            scoreMealPrompt = """
                Estimate total calories, proteinGrams, carbsGrams, fatsGrams, and fiberGrams
                for the confirmed ingredient list. Score the meal from 1.0 to 5.0 against the
                specified userGoal and remaining daily budget. Return exactly one concise,
                practical actionableTip tailored to regional Indian/home-cooked swaps.
                Respond strictly matching the provided JSON schema.
            """.trimIndent(),
            dailyScanQuotaCap = 12,
            stepOneThinkingLevel = SupportedThinkingLevel.LOW,
            stepThreeThinkingLevel = SupportedThinkingLevel.LOW,
        )
    }
}
