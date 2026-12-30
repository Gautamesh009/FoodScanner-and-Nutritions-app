package com.regionalfoodscanner.app.ui.insights

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.regionalfoodscanner.app.data.model.DayTrendPoint
import com.regionalfoodscanner.app.ui.mock.MockInsightsData
import com.regionalfoodscanner.app.ui.theme.RegionalFoodScannerTheme
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Stateful route connecting [InsightsViewModel] to the stateless screen.
 */
@Composable
fun InsightsRoute(
    viewModel: InsightsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    InsightsScreen(
        uiState = uiState,
        onSelectMetric = viewModel::selectMetric,
        modifier = modifier,
    )
}

/**
 * 7-day offline nutrition trends screen built with pure Jetpack Compose Canvas
 * (zero third-party charting dependencies to keep APK < 20 MB).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InsightsScreen(
    uiState: InsightsUiState,
    onSelectMetric: (TrendMetric) -> Unit,
    modifier: Modifier = Modifier,
) {
    val summary = uiState.summary
    val avgScoreText = String.format(Locale.US, "%.1f", summary.avgGoalScore)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Weekly Insights",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Last 7 days · Offline RoomDB · 0 tokens",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        label = "Avg Calories",
                        value = "${summary.avgCalories}",
                        subtitle = "kcal / day",
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        label = "Avg Protein",
                        value = "${summary.avgProteinGrams.roundToInt()}g",
                        subtitle = "target ${summary.targets.proteinGrams.roundToInt()}g",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    KpiCard(
                        label = "Avg Goal Score",
                        value = "$avgScoreText / 5",
                        subtitle = "${summary.totalMealsLogged} meals",
                        modifier = Modifier.weight(1f),
                    )
                    KpiCard(
                        label = "Logging Streak",
                        value = "${summary.activeStreakDays}d",
                        subtitle = "under kcal: ${summary.daysWithinCalorieTarget}/7",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TrendMetric.entries.forEachIndexed { index, metric ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = TrendMetric.entries.size,
                            ),
                            selected = uiState.selectedMetric == metric,
                            onClick = { onSelectMetric(metric) },
                            label = { Text(metric.label) },
                        )
                    }
                }
            }

            item {
                WeeklyBarChartCard(
                    days = summary.days,
                    metric = uiState.selectedMetric,
                    targetValue = if (uiState.selectedMetric == TrendMetric.CALORIES) {
                        summary.targets.calories.toDouble()
                    } else {
                        summary.targets.proteinGrams
                    },
                )
            }

            item {
                Text(
                    text = "Daily Breakdown",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            items(
                items = summary.days.reversed(),
                key = { "day_${it.epochDay}" },
            ) { day ->
                DayBreakdownRow(
                    day = day,
                    calorieTarget = summary.targets.calories,
                    proteinTarget = summary.targets.proteinGrams,
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WeeklyBarChartCard(
    days: List<DayTrendPoint>,
    metric: TrendMetric,
    targetValue: Double,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val overColor = MaterialTheme.colorScheme.tertiary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val targetLineColor = MaterialTheme.colorScheme.secondary

    val values = days.map { day ->
        if (metric == TrendMetric.CALORIES) day.caloriesConsumed.toDouble() else day.proteinConsumed
    }
    val chartMax = max(targetValue * 1.15, (values.maxOrNull() ?: 0.0) * 1.1).coerceAtLeast(1.0)
    val unitLabel = if (metric == TrendMetric.CALORIES) "kcal" else "g protein"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${metric.label} vs. Target",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Target: ${targetValue.roundToInt()} $unitLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            if (days.isNotEmpty()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                ) {
                    val slotWidth = size.width / days.size
                    val barWidth = slotWidth * 0.54f
                    val chartHeight = size.height

                    days.forEachIndexed { index, _ ->
                        val left = index * slotWidth + (slotWidth - barWidth) / 2f
                        drawRoundRect(
                            color = trackColor,
                            topLeft = Offset(left, 0f),
                            size = Size(barWidth, chartHeight),
                            cornerRadius = CornerRadius(12f, 12f),
                        )

                        val value = values[index]
                        val ratio = (value / chartMax).toFloat().coerceIn(0f, 1f)
                        val barHeight = chartHeight * ratio
                        val color = when {
                            metric == TrendMetric.CALORIES && value > targetValue -> overColor
                            metric == TrendMetric.PROTEIN && value >= targetValue -> barColor
                            metric == TrendMetric.PROTEIN -> overColor.copy(alpha = 0.78f)
                            else -> barColor
                        }
                        if (barHeight > 0f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, chartHeight - barHeight),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(12f, 12f),
                            )
                        }
                    }

                    val targetY = chartHeight * (1f - (targetValue / chartMax).toFloat().coerceIn(0f, 1f))
                    drawLine(
                        color = targetLineColor,
                        start = Offset(0f, targetY),
                        end = Offset(size.width, targetY),
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f),
                    )
                }

                Row(modifier = Modifier.fillMaxWidth()) {
                    days.forEach { day ->
                        Text(
                            text = day.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayBreakdownRow(
    day: DayTrendPoint,
    calorieTarget: Int,
    proteinTarget: Double,
) {
    val scoreText = if (day.mealsLoggedCount > 0) {
        String.format(Locale.US, "%.1f", day.avgGoalScore)
    } else {
        "—"
    }
    val withinCalories = day.mealsLoggedCount > 0 && day.caloriesConsumed <= calorieTarget
    val hitProtein = day.mealsLoggedCount > 0 && day.proteinConsumed >= proteinTarget

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${day.dayLabel} · ${day.mealsLoggedCount} meal(s)",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${day.caloriesConsumed} kcal · ${day.proteinConsumed.roundToInt()}g protein" +
                        if (hitProtein) " · protein hit" else if (withinCalories) " · on track" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(
                    alpha = if (day.mealsLoggedCount > 0) 0.7f else 0.25f,
                ),
            ) {
                Text(
                    text = scoreText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Preview(showBackground = true, name = "Insights — Calories Trend")
@Composable
private fun InsightsCaloriesPreview() {
    RegionalFoodScannerTheme {
        InsightsScreen(
            uiState = MockInsightsData.caloriesState(),
            onSelectMetric = {},
        )
    }
}

@Preview(showBackground = true, name = "Insights — Protein Trend")
@Composable
private fun InsightsProteinPreview() {
    RegionalFoodScannerTheme {
        InsightsScreen(
            uiState = MockInsightsData.proteinState(),
            onSelectMetric = {},
        )
    }
}

@Preview(showBackground = true, name = "Insights — Dark Mode")
@Composable
private fun InsightsDarkPreview() {
    RegionalFoodScannerTheme(darkTheme = true) {
        InsightsScreen(
            uiState = MockInsightsData.caloriesState(),
            onSelectMetric = {},
        )
    }
}
