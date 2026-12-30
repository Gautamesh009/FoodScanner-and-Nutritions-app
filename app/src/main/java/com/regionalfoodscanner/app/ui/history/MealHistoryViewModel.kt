package com.regionalfoodscanner.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.LoggedMealRecord
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.data.offline.OfflineRecipeMatcher
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

enum class HistoryTab(val label: String) {
    TODAY_MEALS("Today's Meals"),
    RECIPE_BALANCER("Offline Recipes"),
}

data class MealHistoryUiState(
    val dailySummary: DailyMacroSummary = DailyMacroSummary(
        epochDay = LocalDate.now().toEpochDay(),
        targets = MacroTargets(),
        caloriesConsumed = 0,
        proteinConsumed = 0.0,
        carbsConsumed = 0.0,
        fatsConsumed = 0.0,
        fiberConsumed = 0.0,
        mealsLoggedCount = 0,
    ),
    val todayMeals: List<LoggedMealRecord> = emptyList(),
    val filteredRecipes: List<RecipeSuggestion> = emptyList(),
    val totalRecipeCount: Int = 0,
    val preferVegetarian: Boolean = false,
    val onlyWithinCeilings: Boolean = true,
    val expandedMealId: Long? = null,
    val selectedTab: HistoryTab = HistoryTab.TODAY_MEALS,
    val statusMessage: String? = null,
)

/**
 * 100% offline ViewModel backed by RoomDB + Preferences DataStore (zero cloud calls).
 */
class MealHistoryViewModel(
    private val repository: FoodScannerRepository,
) : ViewModel() {

    private val onlyWithinCeilingsFlow = MutableStateFlow(true)
    private val _uiState = MutableStateFlow(MealHistoryUiState())
    val uiState: StateFlow<MealHistoryUiState> = _uiState.asStateFlow()

    init {
        observeHistoryAndRecipes()
    }

    private fun observeHistoryAndRecipes() {
        viewModelScope.launch {
            combine(
                repository.observeTodaySummary(),
                repository.observeTodayMeals(),
                repository.observeAllOfflineRecipes(),
                repository.observePreferVegetarian(),
                onlyWithinCeilingsFlow,
            ) { summary, meals, allRecipes, vegOnly, fitCeilingsOnly ->
                val filtered = OfflineRecipeMatcher.filterSuggestions(
                    catalog = allRecipes,
                    remainingCalories = summary.caloriesRemaining,
                    remainingProteinGrams = summary.proteinRemaining,
                    vegetarianOnly = vegOnly,
                    onlyWithinCeilings = fitCeilingsOnly,
                )
                HistorySnapshot(summary, meals, filtered, allRecipes.size, vegOnly, fitCeilingsOnly)
            }.collect { snap ->
                _uiState.update { state ->
                    state.copy(
                        dailySummary = snap.summary,
                        todayMeals = snap.meals,
                        filteredRecipes = snap.filteredRecipes,
                        totalRecipeCount = snap.totalRecipes,
                        preferVegetarian = snap.vegOnly,
                        onlyWithinCeilings = snap.fitCeilingsOnly,
                        expandedMealId = state.expandedMealId
                            ?.takeIf { id -> snap.meals.any { it.id == id } },
                    )
                }
            }
        }
    }

    fun selectTab(tab: HistoryTab) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun toggleMealExpanded(mealId: Long) {
        _uiState.update { state ->
            val next = if (state.expandedMealId == mealId) null else mealId
            state.copy(expandedMealId = next)
        }
    }

    fun toggleVegetarianOnly() {
        val next = !_uiState.value.preferVegetarian
        viewModelScope.launch {
            repository.setPreferVegetarian(next)
        }
    }

    fun toggleWithinCeilingsOnly() {
        onlyWithinCeilingsFlow.update { !it }
    }

    fun deleteMeal(meal: LoggedMealRecord) {
        viewModelScope.launch {
            repository.deleteLoggedMeal(meal.id)
            _uiState.update { it.copy(statusMessage = "Removed ${meal.mealName}") }
        }
    }

    fun logOfflineRecipe(recipe: RecipeSuggestion) {
        val goal = _uiState.value.dailySummary.targets.goal
        viewModelScope.launch {
            repository.logOfflineRecipe(recipe, goal)
            _uiState.update {
                it.copy(statusMessage = "Logged ${recipe.name} offline (0 tokens)")
            }
        }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private data class HistorySnapshot(
        val summary: DailyMacroSummary,
        val meals: List<LoggedMealRecord>,
        val filteredRecipes: List<RecipeSuggestion>,
        val totalRecipes: Int,
        val vegOnly: Boolean,
        val fitCeilingsOnly: Boolean,
    )

    class Factory(
        private val repository: FoodScannerRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MealHistoryViewModel(repository) as T
        }
    }
}
