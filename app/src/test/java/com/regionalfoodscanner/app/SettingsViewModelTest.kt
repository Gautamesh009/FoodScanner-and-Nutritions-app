package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.DetectIngredientsResponse
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.model.ScanQuotaStatus
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import com.regionalfoodscanner.app.data.repository.ScoredMealResult
import com.regionalfoodscanner.app.ui.settings.AccountLinker
import com.regionalfoodscanner.app.ui.settings.AccountStatus
import com.regionalfoodscanner.app.ui.settings.SettingsViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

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
    fun saveCustomTargets_rejectsOutOfRangeAndPersistsValidValues() = runTest {
        // Arrange
        val repo = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repo, FakeAccountLinker())
        advanceUntilIdle()

        // Act: invalid calories
        viewModel.onCaloriesChanged("500")
        viewModel.saveCustomTargets()
        advanceUntilIdle()

        // Assert
        assertNotNull(viewModel.uiState.value.validationError)
        assertEquals(1800, repo.targets.value.calories)

        // Act: valid custom targets
        viewModel.onCaloriesChanged("2150")
        viewModel.onProteinChanged("155")
        viewModel.saveCustomTargets()
        advanceUntilIdle()

        // Assert
        assertNull(viewModel.uiState.value.validationError)
        assertEquals(2150, repo.targets.value.calories)
        assertEquals(155.0, repo.targets.value.proteinGrams, 0.001)
    }

    @Test
    fun toggleSwitches_persistVegetarianAndRepeatCacheFlags() = runTest {
        // Arrange
        val repo = FakeSettingsRepository()
        val viewModel = SettingsViewModel(repo, FakeAccountLinker())
        advanceUntilIdle()

        // Act
        viewModel.togglePreferVegetarian()
        viewModel.toggleRepeatCache()
        advanceUntilIdle()

        // Assert
        assertTrue(repo.vegOnly.value)
        assertFalse(repo.repeatCache.value)
    }

    @Test
    fun linkGoogleAccount_ignoresDuplicateCallsWhileInFlight() = runTest {
        // Arrange
        val gate = CompletableDeferred<Unit>()
        val linker = FakeAccountLinker(linkGate = gate)
        val viewModel = SettingsViewModel(FakeSettingsRepository(), linker)
        advanceUntilIdle()

        // Act
        viewModel.linkGoogleAccount("token_1")
        assertTrue(viewModel.uiState.value.isLinkingGoogle)
        viewModel.linkGoogleAccount("token_2")
        gate.complete(Unit)
        advanceUntilIdle()

        // Assert
        assertEquals(1, linker.linkAttempts)
        assertFalse(viewModel.uiState.value.isLinkingGoogle)
        assertFalse(viewModel.uiState.value.accountStatus.isAnonymous)
        assertEquals("runner@example.com", viewModel.uiState.value.accountStatus.linkedEmail)
    }

    private class FakeAccountLinker(
        private val linkGate: CompletableDeferred<Unit>? = null,
    ) : AccountLinker {
        var linkAttempts: Int = 0
        private var status = AccountStatus(
            uid = "anon12345678",
            isAnonymous = true,
            isCloudAvailable = true,
        )

        override fun currentStatus(): AccountStatus = status

        override suspend fun linkWithGoogleIdToken(idToken: String): Result<AccountStatus> {
            linkAttempts += 1
            linkGate?.await()
            status = status.copy(
                isAnonymous = false,
                linkedEmail = "runner@example.com",
            )
            return Result.success(status)
        }
    }

    private class FakeSettingsRepository : FoodScannerRepository {
        val targets = MutableStateFlow(MacroTargets(goal = UserGoal.FAT_LOSS))
        val vegOnly = MutableStateFlow(false)
        val repeatCache = MutableStateFlow(true)

        override fun observeMacroTargets(): Flow<MacroTargets> = targets
        override fun observePreferVegetarian(): Flow<Boolean> = vegOnly
        override fun observeRepeatCacheEnabled(): Flow<Boolean> = repeatCache

        override suspend fun updateGoal(goal: UserGoal) {
            targets.value = MacroTargets(goal = goal)
        }

        override suspend fun updateCustomTargets(targets: MacroTargets) {
            this.targets.value = targets
        }

        override suspend fun setPreferVegetarian(enabled: Boolean) {
            vegOnly.value = enabled
        }

        override suspend fun setRepeatCacheEnabled(enabled: Boolean) {
            repeatCache.value = enabled
        }

        override fun observeTodaySummary(): Flow<DailyMacroSummary> = MutableStateFlow(
            DailyMacroSummary(
                epochDay = LocalDate.now().toEpochDay(),
                targets = targets.value,
                caloriesConsumed = 0,
                proteinConsumed = 0.0,
                carbsConsumed = 0.0,
                fatsConsumed = 0.0,
                fiberConsumed = 0.0,
                mealsLoggedCount = 0,
            ),
        )

        override suspend fun ensureSessionAndQuota(): ScanQuotaStatus? = null
        override suspend fun detectIngredientsFromPhoto(
            compressedJpeg: ByteArray,
        ): Result<DetectIngredientsResponse> = Result.failure(UnsupportedOperationException())

        override suspend fun scoreAndLogConfirmedMeal(
            mealName: String,
            cuisineTag: String,
            ingredients: List<ConfirmedIngredient>,
            userGoal: UserGoal,
        ): Result<ScoredMealResult> = Result.failure(UnsupportedOperationException())

        override suspend fun getOfflineSuggestions(
            remainingCalories: Int,
            remainingProteinGrams: Double,
            goal: UserGoal,
        ): List<RecipeSuggestion> = emptyList()
    }
}
