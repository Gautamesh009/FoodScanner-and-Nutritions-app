package com.regionalfoodscanner.app.ui.mock

import com.regionalfoodscanner.app.data.model.DayTrendPoint
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.model.WeeklyInsightsSummary
import com.regionalfoodscanner.app.ui.insights.InsightsUiState
import com.regionalfoodscanner.app.ui.insights.TrendMetric
import java.time.LocalDate

/**
 * Realistic 7-day mock insights fixture for Compose `@Preview`s.
 */
object MockInsightsData {

    fun sampleSummary(): WeeklyInsightsSummary {
        val today = LocalDate.now().toEpochDay()
        val sampleDays = listOf(
            DayTrendPoint(today - 6, "Thu", 1720, 118.0, 4.1, 3),
            DayTrendPoint(today - 5, "Fri", 1960, 102.0, 3.4, 3),
            DayTrendPoint(today - 4, "Sat", 1680, 132.0, 4.5, 3),
            DayTrendPoint(today - 3, "Sun", 1790, 128.0, 4.2, 4),
            DayTrendPoint(today - 2, "Mon", 1640, 136.0, 4.6, 3),
            DayTrendPoint(today - 1, "Tue", 1755, 131.0, 4.3, 3),
            DayTrendPoint(today, "Wed", 1455, 108.0, 4.2, 2),
        )
        return WeeklyInsightsSummary(
            targets = MacroTargets(goal = UserGoal.FAT_LOSS, calories = 1800, proteinGrams = 130.0),
            days = sampleDays,
            avgCalories = 1714,
            avgProteinGrams = 122.1,
            avgGoalScore = 4.2,
            daysWithinCalorieTarget = 6,
            daysMeetingProteinTarget = 3,
            activeStreakDays = 7,
            totalMealsLogged = 21,
        )
    }

    fun caloriesState(): InsightsUiState = InsightsUiState(
        summary = sampleSummary(),
        selectedMetric = TrendMetric.CALORIES,
    )

    fun proteinState(): InsightsUiState = InsightsUiState(
        summary = sampleSummary(),
        selectedMetric = TrendMetric.PROTEIN,
    )
}
