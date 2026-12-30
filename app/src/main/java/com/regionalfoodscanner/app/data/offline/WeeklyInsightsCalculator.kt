package com.regionalfoodscanner.app.data.offline

import com.regionalfoodscanner.app.data.local.dao.DailyInsightRow
import com.regionalfoodscanner.app.data.model.DayTrendPoint
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.WeeklyInsightsSummary
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/**
 * Pure-Kotlin aggregator turning RoomDB daily rows into a contiguous 7-day
 * offline insights summary (zero cloud calls).
 */
object WeeklyInsightsCalculator {

    fun buildSummary(
        rows: List<DailyInsightRow>,
        targets: MacroTargets,
        endEpochDay: Long = LocalDate.now().toEpochDay(),
        windowDays: Int = 7,
    ): WeeklyInsightsSummary {
        val safeWindow = windowDays.coerceAtLeast(1)
        val byDay = rows.associateBy { it.epochDay }
        val startEpochDay = endEpochDay - (safeWindow - 1)

        val points = (startEpochDay..endEpochDay).map { epochDay ->
            val row = byDay[epochDay]
            val dayLabel = LocalDate.ofEpochDay(epochDay)
                .dayOfWeek
                .getDisplayName(TextStyle.SHORT, Locale.US)
                .take(3)
            DayTrendPoint(
                epochDay = epochDay,
                dayLabel = dayLabel,
                caloriesConsumed = row?.caloriesConsumed ?: 0,
                proteinConsumed = row?.proteinConsumed ?: 0.0,
                avgGoalScore = row?.avgGoalScore ?: 0.0,
                mealsLoggedCount = row?.mealsLoggedCount ?: 0,
            )
        }

        val loggedDays = points.filter { it.mealsLoggedCount > 0 }
        val avgCalories = if (loggedDays.isEmpty()) 0 else {
            loggedDays.sumOf { it.caloriesConsumed } / loggedDays.size
        }
        val avgProtein = if (loggedDays.isEmpty()) 0.0 else {
            loggedDays.sumOf { it.proteinConsumed } / loggedDays.size
        }
        val avgScore = if (loggedDays.isEmpty()) 0.0 else {
            loggedDays.sumOf { it.avgGoalScore } / loggedDays.size
        }

        val withinCalories = loggedDays.count { it.caloriesConsumed <= targets.calories }
        val meetingProtein = loggedDays.count { it.proteinConsumed >= targets.proteinGrams }
        val streak = calculateStreak(byDay, endEpochDay)

        return WeeklyInsightsSummary(
            targets = targets,
            days = points,
            avgCalories = avgCalories,
            avgProteinGrams = avgProtein,
            avgGoalScore = avgScore,
            daysWithinCalorieTarget = withinCalories,
            daysMeetingProteinTarget = meetingProtein,
            activeStreakDays = streak,
            totalMealsLogged = loggedDays.sumOf { it.mealsLoggedCount },
        )
    }

    /**
     * Counts consecutive days with at least one logged meal ending today.
     * Grants a one-day grace window if today has no logged meal yet.
     */
    private fun calculateStreak(
        byDay: Map<Long, DailyInsightRow>,
        endEpochDay: Long,
    ): Int {
        val anchorDay = if ((byDay[endEpochDay]?.mealsLoggedCount ?: 0) > 0) {
            endEpochDay
        } else {
            endEpochDay - 1
        }
        var streak = 0
        var cursor = anchorDay
        while ((byDay[cursor]?.mealsLoggedCount ?: 0) > 0) {
            streak += 1
            cursor -= 1
        }
        return streak
    }
}
