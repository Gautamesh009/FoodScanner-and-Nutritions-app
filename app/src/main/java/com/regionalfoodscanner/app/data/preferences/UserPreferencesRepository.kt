package com.regionalfoodscanner.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.UserGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "food_scanner_prefs",
)

/**
 * Preferences DataStore backing user goal, macro targets, and feature flags.
 */
class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val USER_GOAL = stringPreferencesKey("user_goal")
        val TARGET_CALORIES = intPreferencesKey("target_calories")
        val TARGET_PROTEIN = doublePreferencesKey("target_protein_g")
        val TARGET_CARBS = doublePreferencesKey("target_carbs_g")
        val TARGET_FATS = doublePreferencesKey("target_fats_g")
        val TARGET_FIBER = doublePreferencesKey("target_fiber_g")
        val PREFER_VEGETARIAN = booleanPreferencesKey("prefer_vegetarian")
        val ENABLE_REPEAT_CACHE = booleanPreferencesKey("enable_repeat_cache")
    }

    val macroTargets: Flow<MacroTargets> = context.userPreferencesDataStore.data.map { prefs ->
        val goal = prefs[Keys.USER_GOAL]
            ?.let { raw -> runCatching { UserGoal.valueOf(raw) }.getOrNull() }
            ?: UserGoal.FAT_LOSS
        MacroTargets(
            goal = goal,
            calories = prefs[Keys.TARGET_CALORIES] ?: goal.defaultCalories,
            proteinGrams = prefs[Keys.TARGET_PROTEIN] ?: goal.defaultProteinGrams,
            carbsGrams = prefs[Keys.TARGET_CARBS] ?: goal.defaultCarbsGrams,
            fatsGrams = prefs[Keys.TARGET_FATS] ?: goal.defaultFatsGrams,
            fiberGrams = prefs[Keys.TARGET_FIBER] ?: goal.defaultFiberGrams,
        )
    }

    val preferVegetarian: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.PREFER_VEGETARIAN] ?: false
    }

    val repeatCacheEnabled: Flow<Boolean> = context.userPreferencesDataStore.data.map { prefs ->
        prefs[Keys.ENABLE_REPEAT_CACHE] ?: true
    }

    suspend fun updateGoal(goal: UserGoal) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.USER_GOAL] = goal.name
            prefs[Keys.TARGET_CALORIES] = goal.defaultCalories
            prefs[Keys.TARGET_PROTEIN] = goal.defaultProteinGrams
            prefs[Keys.TARGET_CARBS] = goal.defaultCarbsGrams
            prefs[Keys.TARGET_FATS] = goal.defaultFatsGrams
            prefs[Keys.TARGET_FIBER] = goal.defaultFiberGrams
        }
    }

    suspend fun updateCustomTargets(targets: MacroTargets) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.USER_GOAL] = targets.goal.name
            prefs[Keys.TARGET_CALORIES] = targets.calories.coerceAtLeast(1000)
            prefs[Keys.TARGET_PROTEIN] = targets.proteinGrams.coerceAtLeast(30.0)
            prefs[Keys.TARGET_CARBS] = targets.carbsGrams.coerceAtLeast(30.0)
            prefs[Keys.TARGET_FATS] = targets.fatsGrams.coerceAtLeast(20.0)
            prefs[Keys.TARGET_FIBER] = targets.fiberGrams.coerceAtLeast(10.0)
        }
    }

    suspend fun setPreferVegetarian(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.PREFER_VEGETARIAN] = enabled
        }
    }

    suspend fun setRepeatCacheEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { prefs ->
            prefs[Keys.ENABLE_REPEAT_CACHE] = enabled
        }
    }
}
