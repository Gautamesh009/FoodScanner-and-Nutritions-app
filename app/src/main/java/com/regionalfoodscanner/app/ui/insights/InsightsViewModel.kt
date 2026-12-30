package com.regionalfoodscanner.app.ui.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.regionalfoodscanner.app.data.model.WeeklyInsightsSummary
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class TrendMetric(val label: String) {
    CALORIES("Calories"),
    PROTEIN("Protein"),
}

data class InsightsUiState(
    val summary: WeeklyInsightsSummary = WeeklyInsightsSummary(),
    val selectedMetric: TrendMetric = TrendMetric.CALORIES,
)

/**
 * 100% offline 7-day nutrition insights ViewModel backed by RoomDB (zero cloud calls).
 */
class InsightsViewModel(
    private val repository: FoodScannerRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeWeeklyInsights(windowDays = 7).collect { summary ->
                _uiState.update { it.copy(summary = summary) }
            }
        }
    }

    fun selectMetric(metric: TrendMetric) {
        _uiState.update { it.copy(selectedMetric = metric) }
    }

    class Factory(
        private val repository: FoodScannerRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return InsightsViewModel(repository) as T
        }
    }
}
