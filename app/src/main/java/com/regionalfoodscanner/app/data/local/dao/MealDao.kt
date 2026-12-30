package com.regionalfoodscanner.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.regionalfoodscanner.app.data.local.entity.MealIngredientEntity
import com.regionalfoodscanner.app.data.local.entity.MealLogEntity
import com.regionalfoodscanner.app.data.local.entity.MealWithIngredients
import com.regionalfoodscanner.app.data.local.entity.RepeatMealCacheEntity
import com.regionalfoodscanner.app.data.model.UserGoal
import kotlinx.coroutines.flow.Flow

/**
 * Projection of RoomDB aggregated totals for a single calendar day.
 */
data class DailyTotalsRow(
    val caloriesConsumed: Int,
    val proteinConsumed: Double,
    val carbsConsumed: Double,
    val fatsConsumed: Double,
    val fiberConsumed: Double,
    val mealsLoggedCount: Int,
)

/**
 * Grouped daily nutrition summary row for 7-day trend insights.
 */
data class DailyInsightRow(
    val epochDay: Long,
    val caloriesConsumed: Int,
    val proteinConsumed: Double,
    val avgGoalScore: Double,
    val mealsLoggedCount: Int,
)

@Dao
interface MealDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<MealIngredientEntity>)

    @Transaction
    suspend fun insertMealWithIngredients(
        meal: MealLogEntity,
        ingredients: List<MealIngredientEntity>,
    ): Long {
        val mealId = insertMeal(meal)
        if (ingredients.isNotEmpty()) {
            insertIngredients(ingredients.map { it.copy(mealId = mealId) })
        }
        return mealId
    }

    @Query(
        """
        SELECT
            COALESCE(SUM(calories), 0) AS caloriesConsumed,
            COALESCE(SUM(proteinGrams), 0.0) AS proteinConsumed,
            COALESCE(SUM(carbsGrams), 0.0) AS carbsConsumed,
            COALESCE(SUM(fatsGrams), 0.0) AS fatsConsumed,
            COALESCE(SUM(fiberGrams), 0.0) AS fiberConsumed,
            COUNT(*) AS mealsLoggedCount
        FROM meal_logs
        WHERE epochDay = :epochDay
        """,
    )
    fun observeDailyTotals(epochDay: Long): Flow<DailyTotalsRow>

    @Query("SELECT * FROM meal_logs WHERE epochDay = :epochDay ORDER BY timestampEpochMs DESC")
    fun observeMealsForDay(epochDay: Long): Flow<List<MealLogEntity>>

    @Transaction
    @Query("SELECT * FROM meal_logs WHERE epochDay = :epochDay ORDER BY timestampEpochMs DESC")
    fun observeMealsWithIngredientsForDay(epochDay: Long): Flow<List<MealWithIngredients>>

    @Query(
        """
        SELECT * FROM repeat_meal_cache
        WHERE cacheSignature = :signature AND userGoal = :goal
        LIMIT 1
        """,
    )
    suspend fun findCachedMeal(signature: String, goal: UserGoal): RepeatMealCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCachedMeal(entry: RepeatMealCacheEntity)

    @Query(
        """
        UPDATE repeat_meal_cache
        SET hitCount = hitCount + 1, lastUsedEpochMs = :nowEpochMs
        WHERE cacheSignature = :signature AND userGoal = :goal
        """,
    )
    suspend fun recordCacheHit(signature: String, goal: UserGoal, nowEpochMs: Long)

    @Query(
        """
        SELECT
            epochDay,
            COALESCE(SUM(calories), 0) AS caloriesConsumed,
            COALESCE(SUM(proteinGrams), 0.0) AS proteinConsumed,
            COALESCE(AVG(goalScore), 0.0) AS avgGoalScore,
            COUNT(*) AS mealsLoggedCount
        FROM meal_logs
        WHERE epochDay BETWEEN :startEpochDay AND :endEpochDay
        GROUP BY epochDay
        ORDER BY epochDay ASC
        """,
    )
    fun observeDailyInsightsBetween(
        startEpochDay: Long,
        endEpochDay: Long,
    ): Flow<List<DailyInsightRow>>

    @Query("DELETE FROM meal_logs WHERE id = :mealId")
    suspend fun deleteMealById(mealId: Long)
}
