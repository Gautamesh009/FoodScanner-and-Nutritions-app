package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.LoggedMealRecord
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import com.regionalfoodscanner.app.data.repository.ScoredMealResult
import com.regionalfoodscanner.app.ui.history.MealHistoryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MealHistoryViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun vegetarianAndCeilingFilters_narrowRecipeListLocally() = runTest {
        // Arrange
        val fakeRepo = FakeHistoryRepository()
        val viewModel = MealHistoryViewModel(fakeRepo)
        advanceUntilIdle()

        // Default: fits both ceilings (remaining 300 kcal, 25g protein), vegOff
        assertEquals(2, viewModel.uiState.value.filteredRecipes.size)

        // Act: toggle Veg Only
        viewModel.toggleVegetarianOnly()
        advanceUntilIdle()

        // Assert
        assertTrue(viewModel.uiState.value.preferVegetarian)
        assertEquals(1, viewModel.uiState.value.filteredRecipes.size)
        assertEquals("Curd Chana Bowl", viewModel.uiState.value.filteredRecipes.first().name)

        // Act: turn off ceiling filter
        viewModel.toggleWithinCeilingsOnly()
        advanceUntilIdle()

        // Assert: now both veg recipes show (light + heavy)
        assertEquals(2, viewModel.uiState.value.filteredRecipes.size)
        assertEquals(0, fakeRepo.cloudCalls)
    }

    @Test
    fun logOfflineRecipeAndDeleteMeal_updateLocalStateWithZeroCloudCalls() = runTest {
        // Arrange
        val fakeRepo = FakeHistoryRepository()
        val viewModel = MealHistoryViewModel(fakeRepo)
        advanceUntilIdle()
        val recipe = fakeRepo.recipes.value.first()

        // Act: log offline recipe
        viewModel.logOfflineRecipe(recipe)
        advanceUntilIdle()

        // Assert
        assertEquals(2, viewModel.uiState.value.todayMeals.size)
        assertEquals(0, fakeRepo.cloudCalls)

        // Act: delete the first meal
        val firstMeal = viewModel.uiState.value.todayMeals.first()
        viewModel.deleteMeal(firstMeal)
        advanceUntilIdle()

        // Assert
        assertEquals(1, viewModel.uiState.value.todayMeals.size)
        assertEquals(0, fakeRepo.cloudCalls)
    }

    private class FakeHistoryRepository : FoodScannerRepository {
        var cloudCalls: Int = 0
        private var nextId = 2L

        val summary = MutableStateFlow(
            DailyMacroSummary(
                epochDay = LocalDate.now().toEpochDay(),
                targets = MacroTargets(goal = UserGoal.FAT_LOSS, calories = 1800, proteinGrams = 130.0),
                caloriesConsumed = 1500,
                proteinConsumed = 105.0,
                carbsConsumed = 150.0,
                fatsConsumed = 45.0,
                fiberConsumed = 20.0,
                mealsLoggedCount = 1,
            ),
        )

        val meals = MutableStateFlow(
            listOf(
                LoggedMealRecord(
                    id = 1L,
                    mealName = "Dal Tadka",
                    cuisineTag = "North Indian",
                    timestampEpochMs = 1_766_996_400_000L,
                    userGoal = UserGoal.FAT_LOSS,
                    calories = 450,
                    proteinGrams = 22.0,
                    carbsGrams = 55.0,
                    fatsGrams = 14.0,
                    fiberGrams = 9.0,
                    goalScore = 4.0,
                    actionableTip = "Nice fiber.",
                    source = MealSource.CLOUD_FLASH_LITE,
                    ingredients = emptyList(),
                ),
            ),
        )

        val recipes = MutableStateFlow(
            listOf(
                RecipeSuggestion(
                    id = 10L, name = "Curd Chana Bowl", cuisineTag = "Indian",
                    calories = 195, proteinGrams = 16.0, carbsGrams = 20.0,
                    fatsGrams = 5.0, fiberGrams = 5.5, prepMinutes = 5,
                    isVegetarian = true, keyIngredients = listOf("Hung Curd"),
                ),
                RecipeSuggestion(
                    id = 11L, name = "Egg White Bhurji", cuisineTag = "Indian",
                    calories = 240, proteinGrams = 24.0, carbsGrams = 18.0,
                    fatsGrams = 6.0, fiberGrams = 3.0, prepMinutes = 10,
                    isVegetarian = false, keyIngredients = listOf("Egg Whites"),
                ),
                RecipeSuggestion(
                    id = 12L, name = "Paneer Thali", cuisineTag = "Indian",
                    calories = 520, proteinGrams = 28.0, carbsGrams = 55.0,
                    fatsGrams = 20.0, fiberGrams = 7.0, prepMinutes = 25,
                    isVegetarian = true, keyIngredients = listOf("Paneer"),
                ),
            ),
        )

        private val vegPref = MutableStateFlow(false)

        override fun observeTodaySummary(): Flow<DailyMacroSummary> = summary
        override fun observeTodayMeals(): Flow<List<LoggedMealRecord>> = meals
        override fun observeAllOfflineRecipes(): Flow<List<RecipeSuggestion>> = recipes
        override fun observePreferVegetarian(): Flow<Boolean> = vegPref

        override suspend fun setPreferVegetarian(enabled: Boolean) {
            vegPref.value = enabled
        }

        override suspend fun deleteLoggedMeal(mealId: Long) {
            meals.value = meals.value.filterNot { it.id == mealId }
        }

        override suspend fun logOfflineRecipe(recipe: RecipeSuggestion, userGoal: UserGoal) {
            val id = nextId++
            meals.value = meals.value + LoggedMealRecord(
                id = id,
                mealName = recipe.name,
                cuisineTag = recipe.cuisineTag,
                timestampEpochMs = 1_767_000_000_000L,
                userGoal = userGoal,
                calories = recipe.calories,
                proteinGrams = recipe.proteinGrams,
                carbsGrams = recipe.carbsGrams,
                fatsGrams = recipe.fatsGrams,
                fiberGrams = recipe.fiberGrams,
                goalScore = 4.3,
                actionableTip = "Logged offline.",
                source = MealSource.OFFLINE_ESTIMATE,
                ingredients = emptyList(),
            )
        }

        override suspend fun updateGoal(goal: UserGoal) {}
        override suspend fun ensureSessionAndQuota(): ScanQuotaStatus? = null

        override suspend fun detectIngredientsFromPhoto(
            compressedJpeg: ByteArray,
        ): Result<DetectIngredientsResponse> {
            cloudCalls += 1
            return Result.failure(UnsupportedOperationException("No cloud calls allowed"))
        }

        override suspend fun scoreAndLogConfirmedMeal(
            mealName: String,
            cuisineTag: String,
            ingredients: List<ConfirmedIngredient>,
            userGoal: UserGoal,
        ): Result<ScoredMealResult> {
            cloudCalls += 1
            return Result.failure(UnsupportedOperationException("No cloud calls allowed"))
        }

        override suspend fun getOfflineSuggestions(
            remainingCalories: Int,
            remainingProteinGrams: Double,
            goal: UserGoal,
        ): List<RecipeSuggestion> = emptyList()
    }
}
