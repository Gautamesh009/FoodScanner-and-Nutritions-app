package com.regionalfoodscanner.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.regionalfoodscanner.app.data.local.entity.OfflineRecipeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface OfflineRecipeDao {

    @Query(
        """
        SELECT * FROM offline_recipes
        WHERE calories <= :maxCalories AND proteinGrams <= :maxProteinGrams
        ORDER BY (proteinGrams * 1.0 / MAX(calories, 1)) DESC
        """,
    )
    suspend fun findRecipesWithinCeilings(
        maxCalories: Int,
        maxProteinGrams: Double,
    ): List<OfflineRecipeEntity>

    @Query("SELECT * FROM offline_recipes ORDER BY name ASC")
    fun observeAllRecipes(): Flow<List<OfflineRecipeEntity>>

    @Query("SELECT COUNT(*) FROM offline_recipes")
    suspend fun countRecipes(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(recipes: List<OfflineRecipeEntity>)
}
