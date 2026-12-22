package com.regionalfoodscanner.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.UserGoal

/**
 * Persisted meal log driving daily Calorie & Protein Consumed vs. Remaining counters.
 */
@Entity(
    tableName = "meal_logs",
    indices = [Index(value = ["epochDay"]), Index(value = ["cacheSignature"])],
)
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val epochDay: Long,
    val timestampEpochMs: Long,
    val mealName: String,
    val cuisineTag: String,
    val userGoal: UserGoal,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatsGrams: Double,
    val fiberGrams: Double,
    val goalScore: Double,
    val actionableTip: String,
    val source: MealSource,
    val cacheSignature: String,
)

/**
 * Individual verified ingredients belonging to a logged meal.
 */
@Entity(
    tableName = "meal_ingredients",
    foreignKeys = [
        ForeignKey(
            entity = MealLogEntity::class,
            parentColumns = ["id"],
            childColumns = ["mealId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index(value = ["mealId"])],
)
data class MealIngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val mealId: Long,
    val name: String,
    val grams: Int,
    val isHiddenEstimate: Boolean,
    val wasUserEdited: Boolean,
)

/**
 * Local repeat-meal cache keyed by normalized ingredient signature + user goal
 * so identical home-cooked meals skip Gemini Flash-Lite (0 cloud tokens)
 * without one goal overwriting another goal's score or tip.
 */
@Entity(
    tableName = "repeat_meal_cache",
    primaryKeys = ["cacheSignature", "userGoal"],
)
data class RepeatMealCacheEntity(
    val cacheSignature: String,
    val userGoal: UserGoal,
    val mealName: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatsGrams: Double,
    val fiberGrams: Double,
    val goalScore: Double,
    val actionableTip: String,
    val hitCount: Int = 1,
    val lastUsedEpochMs: Long,
)

/**
 * Compact (< 2 MB) offline recipe catalog used for universal daily macro balancing.
 */
@Entity(
    tableName = "offline_recipes",
    indices = [
        Index(value = ["calories", "proteinGrams"]),
        Index(value = ["name"], unique = true),
    ],
)
data class OfflineRecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val cuisineTag: String,
    val goalTagsCsv: String,
    val calories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatsGrams: Double,
    val fiberGrams: Double,
    val prepMinutes: Int,
    val isVegetarian: Boolean,
    val keyIngredientsCsv: String,
)

/**
 * Room relation pairing a persisted meal log with its verified ingredients.
 */
data class MealWithIngredients(
    @Embedded
    val meal: MealLogEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "mealId",
    )
    val ingredients: List<MealIngredientEntity>,
)
