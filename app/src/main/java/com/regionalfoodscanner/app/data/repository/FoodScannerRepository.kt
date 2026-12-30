package com.regionalfoodscanner.app.data.repository

import com.regionalfoodscanner.app.data.local.OfflineRecipeSeedData
import com.regionalfoodscanner.app.data.local.dao.MealDao
import com.regionalfoodscanner.app.data.local.dao.OfflineRecipeDao
import com.regionalfoodscanner.app.data.local.entity.MealIngredientEntity
import com.regionalfoodscanner.app.data.local.entity.MealLogEntity
import com.regionalfoodscanner.app.data.local.entity.MealWithIngredients
import com.regionalfoodscanner.app.data.local.entity.RepeatMealCacheEntity
import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.LoggedMealRecord
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.model.WeeklyInsightsSummary
import com.regionalfoodscanner.app.data.model.toCacheSignature
import com.regionalfoodscanner.app.data.offline.OfflineRecipeMatcher
import com.regionalfoodscanner.app.data.offline.OfflineRecipeMatcher.toSuggestion
import com.regionalfoodscanner.app.data.offline.WeeklyInsightsCalculator
import com.regionalfoodscanner.app.data.preferences.UserPreferencesRepository
import com.regionalfoodscanner.app.data.remote.FirebaseAuthManager
import com.regionalfoodscanner.app.data.remote.FirestoreQuotaRepository
import com.regionalfoodscanner.app.data.remote.GeminiFoodAnalyzer
import com.regionalfoodscanner.app.data.remote.QuotaExceededException
import com.regionalfoodscanner.app.data.remote.RemoteConfigManager
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.time.LocalDate

data class ScoredMealResult(
    val score: MealScoreResponse,
    val source: MealSource,
    val updatedQuota: ScanQuotaStatus?,
)

interface FoodScannerRepository {
    fun observeTodaySummary(): Flow<DailyMacroSummary>
    suspend fun updateGoal(goal: UserGoal)
    suspend fun ensureSessionAndQuota(): ScanQuotaStatus?
    suspend fun detectIngredientsFromPhoto(compressedJpeg: ByteArray): Result<DetectIngredientsResponse>
    suspend fun scoreAndLogConfirmedMeal(
        mealName: String,
        cuisineTag: String,
        ingredients: List<ConfirmedIngredient>,
        userGoal: UserGoal,
    ): Result<ScoredMealResult>
    suspend fun getOfflineSuggestions(
        remainingCalories: Int,
        remainingProteinGrams: Double,
        goal: UserGoal,
    ): List<RecipeSuggestion>
    fun observeTodayMeals(): Flow<List<LoggedMealRecord>> = kotlinx.coroutines.flow.flowOf(emptyList())
    fun observeWeeklyInsights(windowDays: Int = 7): Flow<WeeklyInsightsSummary> =
        kotlinx.coroutines.flow.flowOf(WeeklyInsightsSummary())
    fun observeAllOfflineRecipes(): Flow<List<RecipeSuggestion>> = kotlinx.coroutines.flow.flowOf(emptyList())
    fun observePreferVegetarian(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(false)
    fun observeRepeatCacheEnabled(): Flow<Boolean> = kotlinx.coroutines.flow.flowOf(true)
    fun observeMacroTargets(): Flow<MacroTargets> = kotlinx.coroutines.flow.flowOf(MacroTargets())
    suspend fun updateCustomTargets(targets: MacroTargets) {}
    suspend fun setPreferVegetarian(enabled: Boolean) {}
    suspend fun setRepeatCacheEnabled(enabled: Boolean) {}
    suspend fun deleteLoggedMeal(mealId: Long) {}
    suspend fun logOfflineRecipe(recipe: RecipeSuggestion, userGoal: UserGoal) {}
}

class DefaultFoodScannerRepository(
    private val mealDao: MealDao,
    private val recipeDao: OfflineRecipeDao,
    private val preferencesRepository: UserPreferencesRepository,
    private val authManager: FirebaseAuthManager,
    private val quotaRepository: FirestoreQuotaRepository,
    private val geminiAnalyzer: GeminiFoodAnalyzer,
    private val remoteConfigManager: RemoteConfigManager,
    private val isCloudAvailable: () -> Boolean,
) : FoodScannerRepository {

    override fun observeTodaySummary(): Flow<DailyMacroSummary> {
        val today = LocalDate.now().toEpochDay()
        return combine(
            preferencesRepository.macroTargets,
            mealDao.observeDailyTotals(today),
        ) { targets, totals ->
            DailyMacroSummary(
                epochDay = today,
                targets = targets,
                caloriesConsumed = totals.caloriesConsumed,
                proteinConsumed = totals.proteinConsumed,
                carbsConsumed = totals.carbsConsumed,
                fatsConsumed = totals.fatsConsumed,
                fiberConsumed = totals.fiberConsumed,
                mealsLoggedCount = totals.mealsLoggedCount,
            )
        }
    }

    override suspend fun updateGoal(goal: UserGoal) {
        preferencesRepository.updateGoal(goal)
    }

    override suspend fun ensureSessionAndQuota(): ScanQuotaStatus? {
        if (!isCloudAvailable()) return null
        remoteConfigManager.fetchAndActivate()
        val uid = authManager.ensureSignedInAnonymously().getOrNull() ?: return null
        return quotaRepository.getQuotaStatus(uid).getOrNull()
    }

    override suspend fun detectIngredientsFromPhoto(
        compressedJpeg: ByteArray,
    ): Result<DetectIngredientsResponse> = runCatching {
        check(isCloudAvailable()) {
            "Cloud scan unavailable. Add app/google-services.json or use the sample meal flow."
        }
        remoteConfigManager.fetchAndActivate()
        val uid = authManager.ensureSignedInAnonymously().getOrThrow()

        // Fail fast if daily cap is reached before paying for a Gemini Flash call.
        val quotaBefore = quotaRepository.getQuotaStatus(uid).getOrThrow()
        if (quotaBefore.isExhausted) {
            throw QuotaExceededException(
                "Daily scan quota reached (${quotaBefore.usedToday}/${quotaBefore.dailyCap}).",
            )
        }

        // Only increment the atomic Firestore counter after Gemini Flash succeeds.
        val detected = geminiAnalyzer.detectIngredients(compressedJpeg).getOrThrow()
        quotaRepository.incrementScanCounter(uid)
        detected
    }

    override suspend fun scoreAndLogConfirmedMeal(
        mealName: String,
        cuisineTag: String,
        ingredients: List<ConfirmedIngredient>,
        userGoal: UserGoal,
    ): Result<ScoredMealResult> = runCatching {
        val summaryBefore = observeTodaySummary().first()
        val signature = ingredients.toCacheSignature()
        val nowMs = System.currentTimeMillis()
        val today = LocalDate.now().toEpochDay()

        // 1) Repeat-meal cache check (0 cloud tokens!) when enabled in Settings
        val useRepeatCache = preferencesRepository.repeatCacheEnabled.first()
        val cached = if (useRepeatCache) mealDao.findCachedMeal(signature, userGoal) else null
        val (score, source, updatedQuota) = if (cached != null) {
            mealDao.recordCacheHit(signature, userGoal, nowMs)
            Triple(
                MealScoreResponse(
                    calories = cached.calories,
                    proteinGrams = cached.proteinGrams,
                    carbsGrams = cached.carbsGrams,
                    fatsGrams = cached.fatsGrams,
                    fiberGrams = cached.fiberGrams,
                    goalScore = cached.goalScore,
                    actionableTip = cached.actionableTip,
                ),
                MealSource.REPEAT_CACHE,
                null,
            )
        } else if (isCloudAvailable()) {
            // 2) Step 3: Text-only Gemini Flash-Lite call
            val uid = authManager.ensureSignedInAnonymously().getOrThrow()
            val cloudScore = geminiAnalyzer.scoreConfirmedMeal(
                mealName = mealName,
                ingredients = ingredients,
                userGoal = userGoal,
                remainingCalories = summaryBefore.caloriesRemaining,
                remainingProteinGrams = summaryBefore.proteinRemaining,
            ).getOrThrow()
            val quota = quotaRepository.getQuotaStatus(uid).getOrNull()
            Triple(cloudScore, MealSource.CLOUD_FLASH_LITE, quota)
        } else {
            // 3) Offline deterministic fallback for preview/unconfigured environments
            Triple(
                buildOfflineEstimate(ingredients, userGoal),
                MealSource.OFFLINE_ESTIMATE,
                null,
            )
        }

        persistMealAndCache(
            today = today,
            nowMs = nowMs,
            mealName = mealName,
            cuisineTag = cuisineTag,
            userGoal = userGoal,
            ingredients = ingredients,
            score = score,
            source = source,
            signature = signature,
            cacheResult = useRepeatCache,
        )
        ScoredMealResult(score = score, source = source, updatedQuota = updatedQuota)
    }

    override suspend fun getOfflineSuggestions(
        remainingCalories: Int,
        remainingProteinGrams: Double,
        goal: UserGoal,
    ): List<RecipeSuggestion> {
        ensureOfflineRecipesSeeded()
        val vegOnly = preferencesRepository.preferVegetarian.first()
        val candidates = recipeDao.findRecipesWithinCeilings(
            maxCalories = remainingCalories,
            maxProteinGrams = remainingProteinGrams,
        )
        return OfflineRecipeMatcher.matchWithinCeilings(
            catalog = candidates,
            remainingCalories = remainingCalories,
            remainingProteinGrams = remainingProteinGrams,
            goal = goal,
            vegetarianOnly = vegOnly,
            limit = 3,
        )
    }

    override fun observeTodayMeals(): Flow<List<LoggedMealRecord>> {
        val today = LocalDate.now().toEpochDay()
        return mealDao.observeMealsWithIngredientsForDay(today)
            .map { rows -> rows.map { it.toLoggedMealRecord() } }
    }

    override fun observeWeeklyInsights(windowDays: Int): Flow<WeeklyInsightsSummary> {
        val today = LocalDate.now().toEpochDay()
        val startDay = today - (windowDays.coerceAtLeast(1) - 1)
        return combine(
            preferencesRepository.macroTargets,
            mealDao.observeDailyInsightsBetween(startEpochDay = startDay, endEpochDay = today),
        ) { targets, rows ->
            WeeklyInsightsCalculator.buildSummary(
                rows = rows,
                targets = targets,
                endEpochDay = today,
                windowDays = windowDays,
            )
        }
    }

    override fun observeAllOfflineRecipes(): Flow<List<RecipeSuggestion>> {
        return recipeDao.observeAllRecipes()
            .onStart { ensureOfflineRecipesSeeded() }
            .map { entities -> entities.map { it.toSuggestion() } }
    }

    override fun observePreferVegetarian(): Flow<Boolean> = preferencesRepository.preferVegetarian

    override fun observeRepeatCacheEnabled(): Flow<Boolean> = preferencesRepository.repeatCacheEnabled

    override fun observeMacroTargets(): Flow<MacroTargets> = preferencesRepository.macroTargets

    override suspend fun updateCustomTargets(targets: MacroTargets) {
        preferencesRepository.updateCustomTargets(targets)
    }

    override suspend fun setPreferVegetarian(enabled: Boolean) {
        preferencesRepository.setPreferVegetarian(enabled)
    }

    override suspend fun setRepeatCacheEnabled(enabled: Boolean) {
        preferencesRepository.setRepeatCacheEnabled(enabled)
    }

    override suspend fun deleteLoggedMeal(mealId: Long) {
        mealDao.deleteMealById(mealId)
    }

    override suspend fun logOfflineRecipe(recipe: RecipeSuggestion, userGoal: UserGoal) {
        val today = LocalDate.now().toEpochDay()
        val nowMs = System.currentTimeMillis()
        val mealEntity = MealLogEntity(
            epochDay = today,
            timestampEpochMs = nowMs,
            mealName = recipe.name,
            cuisineTag = recipe.cuisineTag,
            userGoal = userGoal,
            calories = recipe.calories,
            proteinGrams = recipe.proteinGrams,
            carbsGrams = recipe.carbsGrams,
            fatsGrams = recipe.fatsGrams,
            fiberGrams = recipe.fiberGrams,
            goalScore = 4.3,
            actionableTip = "Logged offline from your balanced recipe catalog (${recipe.prepMinutes} min prep).",
            source = MealSource.OFFLINE_ESTIMATE,
            cacheSignature = "offline_recipe_${recipe.id}_${recipe.name.lowercase()}",
        )
        val ingredientEntities = recipe.keyIngredients.map { name ->
            MealIngredientEntity(
                mealId = 0,
                name = name,
                grams = 0,
                isHiddenEstimate = false,
                wasUserEdited = false,
            )
        }
        mealDao.insertMealWithIngredients(mealEntity, ingredientEntities)
    }

    private suspend fun ensureOfflineRecipesSeeded() {
        if (recipeDao.countRecipes() == 0) {
            recipeDao.insertAll(OfflineRecipeSeedData.recipes)
        }
    }

    private fun MealWithIngredients.toLoggedMealRecord(): LoggedMealRecord = LoggedMealRecord(
        id = meal.id,
        mealName = meal.mealName,
        cuisineTag = meal.cuisineTag,
        timestampEpochMs = meal.timestampEpochMs,
        userGoal = meal.userGoal,
        calories = meal.calories,
        proteinGrams = meal.proteinGrams,
        carbsGrams = meal.carbsGrams,
        fatsGrams = meal.fatsGrams,
        fiberGrams = meal.fiberGrams,
        goalScore = meal.goalScore,
        actionableTip = meal.actionableTip,
        source = meal.source,
        ingredients = ingredients.map { item ->
            ConfirmedIngredient(
                id = "logged_${item.id}",
                name = item.name,
                grams = item.grams,
                isHiddenEstimate = item.isHiddenEstimate,
                wasUserEdited = item.wasUserEdited,
            )
        },
    )

    private suspend fun persistMealAndCache(
        today: Long,
        nowMs: Long,
        mealName: String,
        cuisineTag: String,
        userGoal: UserGoal,
        ingredients: List<ConfirmedIngredient>,
        score: MealScoreResponse,
        source: MealSource,
        signature: String,
        cacheResult: Boolean,
    ) {
        val mealEntity = MealLogEntity(
            epochDay = today,
            timestampEpochMs = nowMs,
            mealName = mealName,
            cuisineTag = cuisineTag,
            userGoal = userGoal,
            calories = score.calories,
            proteinGrams = score.proteinGrams,
            carbsGrams = score.carbsGrams,
            fatsGrams = score.fatsGrams,
            fiberGrams = score.fiberGrams,
            goalScore = score.goalScore,
            actionableTip = score.actionableTip,
            source = source,
            cacheSignature = signature,
        )
        val ingredientEntities = ingredients.map { item ->
            MealIngredientEntity(
                mealId = 0,
                name = item.name,
                grams = item.grams,
                isHiddenEstimate = item.isHiddenEstimate,
                wasUserEdited = item.wasUserEdited,
            )
        }
        mealDao.insertMealWithIngredients(mealEntity, ingredientEntities)

        if (cacheResult && source == MealSource.CLOUD_FLASH_LITE && signature.isNotBlank()) {
            mealDao.upsertCachedMeal(
                RepeatMealCacheEntity(
                    cacheSignature = signature,
                    mealName = mealName,
                    userGoal = userGoal,
                    calories = score.calories,
                    proteinGrams = score.proteinGrams,
                    carbsGrams = score.carbsGrams,
                    fatsGrams = score.fatsGrams,
                    fiberGrams = score.fiberGrams,
                    goalScore = score.goalScore,
                    actionableTip = score.actionableTip,
                    lastUsedEpochMs = nowMs,
                ),
            )
        }
    }

    private fun buildOfflineEstimate(
        ingredients: List<ConfirmedIngredient>,
        goal: UserGoal,
    ): MealScoreResponse {
        val totalGrams = ingredients.sumOf { it.grams }.coerceAtLeast(1)
        val hiddenFatGrams = ingredients.filter { it.isHiddenEstimate }.sumOf { it.grams }
        val nonFatGrams = (totalGrams - hiddenFatGrams).coerceAtLeast(0)

        val calories = (nonFatGrams * 1.35 + hiddenFatGrams * 9.0).toInt()
        val protein = (nonFatGrams * 0.065)
        val carbs = (nonFatGrams * 0.16)
        val fats = (nonFatGrams * 0.03 + hiddenFatGrams * 0.95)
        val fiber = (nonFatGrams * 0.022)
        val score = when (goal) {
            UserGoal.FAT_LOSS -> if (hiddenFatGrams <= 10) 3.8 else 2.9
            UserGoal.MUSCLE_GAIN -> if (protein >= 25.0) 4.2 else 3.2
            UserGoal.MAINTENANCE -> 3.9
        }
        val tip = if (hiddenFatGrams > 10) {
            "Halving the tadka ghee/oil saves ~${(hiddenFatGrams / 2) * 9} kcal while keeping flavor."
        } else {
            "Pair with 100g hung curd or sprouts to raise protein density cleanly."
        }

        return MealScoreResponse(
            calories = calories,
            proteinGrams = protein,
            carbsGrams = carbs,
            fatsGrams = fats,
            fiberGrams = fiber,
            goalScore = score,
            actionableTip = tip,
        )
    }
}
