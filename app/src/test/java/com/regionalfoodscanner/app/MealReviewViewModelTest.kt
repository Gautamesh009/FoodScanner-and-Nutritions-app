package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import com.regionalfoodscanner.app.data.repository.ScoredMealResult
import com.regionalfoodscanner.app.ui.review.MealReviewViewModel
import kotlinx.coroutines.CompletableDeferred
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class MealReviewViewModelTest {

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
    fun localIngredientEdits_makeZeroCloudCalls() = runTest {
        // Arrange
        val fakeRepo = FakeFoodScannerRepository()
        val viewModel = MealReviewViewModel(fakeRepo)
        advanceUntilIdle()
        viewModel.loadSampleMeal()
        val firstId = viewModel.uiState.value.ingredients.first().id

        // Act
        viewModel.updateIngredientGrams(firstId, 220)
        viewModel.addMissingIngredient("Curd", 80, isHiddenFat = false)
        viewModel.removeIngredient(firstId)
        advanceUntilIdle()

        // Assert
        assertEquals(0, fakeRepo.detectCalls)
        assertEquals(0, fakeRepo.scoreCalls)
        assertEquals(3, viewModel.uiState.value.localEditCount)
    }

    @Test
    fun submitConfirmedMeal_blocksDuplicateCallsWhileInFlight() = runTest {
        // Arrange
        val gate = CompletableDeferred<Unit>()
        val fakeRepo = FakeFoodScannerRepository(scoreGate = gate)
        val viewModel = MealReviewViewModel(fakeRepo)
        advanceUntilIdle()
        viewModel.loadSampleMeal()

        // Act
        viewModel.submitConfirmedMeal()
        assertTrue(viewModel.uiState.value.isSubmittingScore)
        assertFalse(viewModel.uiState.value.canSubmitMeal)

        // Second tap while request is still in flight must be ignored
        viewModel.submitConfirmedMeal()
        gate.complete(Unit)
        advanceUntilIdle()

        // Assert
        assertEquals(1, fakeRepo.scoreCalls)
        assertFalse(viewModel.uiState.value.isSubmittingScore)
        assertEquals(4.0, viewModel.uiState.value.scoreResult?.goalScore ?: 0.0, 0.001)
    }

    @Test
    fun resetMealReview_clearsIngredientsAndScoreLocally() = runTest {
        // Arrange
        val fakeRepo = FakeFoodScannerRepository()
        val viewModel = MealReviewViewModel(fakeRepo)
        advanceUntilIdle()
        viewModel.loadSampleMeal()
        viewModel.submitConfirmedMeal()
        advanceUntilIdle()

        // Act
        viewModel.resetMealReview()

        // Assert
        val state = viewModel.uiState.value
        assertTrue(state.ingredients.isEmpty())
        assertEquals(null, state.scoreResult)
        assertEquals(0, state.localEditCount)
        assertEquals(0, fakeRepo.detectCalls)
        assertEquals(1, fakeRepo.scoreCalls)
    }

    @Test
    fun localEdits_areIgnoredWhileScoreRequestIsInFlight() = runTest {
        // Arrange
        val gate = CompletableDeferred<Unit>()
        val fakeRepo = FakeFoodScannerRepository(scoreGate = gate)
        val viewModel = MealReviewViewModel(fakeRepo)
        advanceUntilIdle()
        viewModel.loadSampleMeal()
        val first = viewModel.uiState.value.ingredients.first()

        // Act
        viewModel.submitConfirmedMeal()
        viewModel.updateIngredientGrams(first.id, 999)
        viewModel.removeIngredient(first.id)
        gate.complete(Unit)
        advanceUntilIdle()

        // Assert
        assertEquals(0, viewModel.uiState.value.localEditCount)
        assertEquals(first.grams, viewModel.uiState.value.ingredients.first().grams)
    }

    private class FakeFoodScannerRepository(
        private val scoreGate: CompletableDeferred<Unit>? = null,
    ) : FoodScannerRepository {
        var detectCalls: Int = 0
        var scoreCalls: Int = 0

        private val summary = MutableStateFlow(
            DailyMacroSummary(
                epochDay = LocalDate.now().toEpochDay(),
                targets = MacroTargets(goal = UserGoal.FAT_LOSS),
                caloriesConsumed = 600,
                proteinConsumed = 40.0,
                carbsConsumed = 65.0,
                fatsConsumed = 20.0,
                fiberConsumed = 10.0,
                mealsLoggedCount = 1,
            ),
        )

        override fun observeTodaySummary(): Flow<DailyMacroSummary> = summary

        override suspend fun updateGoal(goal: UserGoal) {
            summary.value = summary.value.copy(targets = MacroTargets(goal = goal))
        }

        override suspend fun ensureSessionAndQuota(): ScanQuotaStatus =
            ScanQuotaStatus(usedToday = 1, dailyCap = 12)

        override suspend fun detectIngredientsFromPhoto(
            compressedJpeg: ByteArray,
        ): Result<DetectIngredientsResponse> {
            detectCalls += 1
            return Result.failure(UnsupportedOperationException("Not used in this test"))
        }

        override suspend fun scoreAndLogConfirmedMeal(
            mealName: String,
            cuisineTag: String,
            ingredients: List<ConfirmedIngredient>,
            userGoal: UserGoal,
        ): Result<ScoredMealResult> {
            scoreCalls += 1
            scoreGate?.await()
            return Result.success(
                ScoredMealResult(
                    score = MealScoreResponse(
                        calories = 450,
                        proteinGrams = 26.0,
                        carbsGrams = 48.0,
                        fatsGrams = 15.0,
                        fiberGrams = 7.0,
                        goalScore = 4.0,
                        actionableTip = "Great protein balance.",
                    ),
                    source = MealSource.CLOUD_FLASH_LITE,
                    updatedQuota = ScanQuotaStatus(usedToday = 2, dailyCap = 12),
                ),
            )
        }

        override suspend fun getOfflineSuggestions(
            remainingCalories: Int,
            remainingProteinGrams: Double,
            goal: UserGoal,
        ): List<RecipeSuggestion> = emptyList()
    }
}
