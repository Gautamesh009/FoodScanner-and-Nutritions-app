package com.regionalfoodscanner.app

import com.regionalfoodscanner.app.data.local.dao.DailyInsightRow
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.offline.WeeklyInsightsCalculator
import org.junit.Assert.assertEquals
import org.junit.Test

class WeeklyInsightsCalculatorTest {

    @Test
    fun buildSummary_zeroFillsMissingDaysAndAveragesOnlyLoggedDays() {
        // Arrange
        val endDay = 20_800L
        val targets = MacroTargets(goal = UserGoal.FAT_LOSS, calories = 1800, proteinGrams = 130.0)
        val rows = listOf(
            DailyInsightRow(endDay - 2, caloriesConsumed = 1700, proteinConsumed = 135.0, avgGoalScore = 4.5, mealsLoggedCount = 3),
            DailyInsightRow(endDay - 1, caloriesConsumed = 1900, proteinConsumed = 115.0, avgGoalScore = 3.5, mealsLoggedCount = 2),
        )

        // Act
        val summary = WeeklyInsightsCalculator.buildSummary(
            rows = rows,
            targets = targets,
            endEpochDay = endDay,
            windowDays = 7,
        )

        // Assert
        assertEquals(7, summary.days.size)
        assertEquals(1800, summary.avgCalories)
        assertEquals(125.0, summary.avgProteinGrams, 0.001)
        assertEquals(4.0, summary.avgGoalScore, 0.001)
        assertEquals(1, summary.daysWithinCalorieTarget)
        assertEquals(1, summary.daysMeetingProteinTarget)
        assertEquals(5, summary.totalMealsLogged)
        // Today has 0 meals yet -> one-day grace preserves streak from yesterday
        assertEquals(2, summary.activeStreakDays)
    }

    @Test
    fun buildSummary_breaksStreakAfterGapDay() {
        // Arrange
        val endDay = 20_800L
        val rows = listOf(
            DailyInsightRow(endDay - 3, 1700, 120.0, 4.0, mealsLoggedCount = 2),
            DailyInsightRow(endDay - 2, 1750, 130.0, 4.2, mealsLoggedCount = 3),
            // Gap at endDay - 1
            DailyInsightRow(endDay, 900, 70.0, 4.1, mealsLoggedCount = 1),
        )

        // Act
        val summary = WeeklyInsightsCalculator.buildSummary(
            rows = rows,
            targets = MacroTargets(),
            endEpochDay = endDay,
            windowDays = 7,
        )

        // Assert
        assertEquals(1, summary.activeStreakDays)
    }
}
