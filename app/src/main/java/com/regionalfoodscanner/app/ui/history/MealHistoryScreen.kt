package com.regionalfoodscanner.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.regionalfoodscanner.app.data.model.LoggedMealRecord
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import com.regionalfoodscanner.app.ui.mock.MockMealHistoryData
import com.regionalfoodscanner.app.ui.review.DailyBudgetCard
import com.regionalfoodscanner.app.ui.theme.RegionalFoodScannerTheme

/**
 * Stateful route connecting [MealHistoryViewModel] to the stateless screen.
 */
@Composable
fun MealHistoryRoute(
    viewModel: MealHistoryViewModel,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MealHistoryScreen(
        uiState = uiState,
        onSelectTab = viewModel::selectTab,
        onToggleMealExpand = viewModel::toggleMealExpanded,
        onDeleteMeal = viewModel::deleteMeal,
        onToggleVegetarianOnly = viewModel::toggleVegetarianOnly,
        onToggleWithinCeilings = viewModel::toggleWithinCeilingsOnly,
        onLogOfflineRecipe = viewModel::logOfflineRecipe,
        onOpenScanner = onOpenScanner,
        onDismissMessage = viewModel::dismissStatusMessage,
        modifier = modifier,
    )
}

/**
 * Today's RoomDB Meal History & Offline Recipe Balancer Compose screen (0 cloud calls).
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MealHistoryScreen(
    uiState: MealHistoryUiState,
    onSelectTab: (HistoryTab) -> Unit,
    onToggleMealExpand: (Long) -> Unit,
    onDeleteMeal: (LoggedMealRecord) -> Unit,
    onToggleVegetarianOnly: () -> Unit,
    onToggleWithinCeilings: () -> Unit,
    onLogOfflineRecipe: (RecipeSuggestion) -> Unit,
    onOpenScanner: () -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val message = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        onDismissMessage()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "History & Recipes",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "100% Offline RoomDB · 0 cloud tokens",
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
                DailyBudgetCard(summary = uiState.dailySummary)
            }

            item {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    HistoryTab.entries.forEachIndexed { index, tab ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = HistoryTab.entries.size,
                            ),
                            selected = uiState.selectedTab == tab,
                            onClick = { onSelectTab(tab) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }

            if (uiState.selectedTab == HistoryTab.TODAY_MEALS) {
                if (uiState.todayMeals.isEmpty()) {
                    item {
                        EmptyHistoryCard(onOpenScanner = onOpenScanner)
                    }
                } else {
                    items(
                        items = uiState.todayMeals,
                        key = { "meal_${it.id}" },
                    ) { meal ->
                        LoggedMealCard(
                            meal = meal,
                            expanded = uiState.expandedMealId == meal.id,
                            onToggleExpand = { onToggleMealExpand(meal.id) },
                            onDelete = { onDeleteMeal(meal) },
                        )
                    }
                }
            } else {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = uiState.preferVegetarian,
                                onClick = onToggleVegetarianOnly,
                                label = { Text("Veg Only") },
                            )
                            FilterChip(
                                selected = uiState.onlyWithinCeilings,
                                onClick = onToggleWithinCeilings,
                                label = { Text("Fits Budget Ceilings") },
                            )
                        }
                        Text(
                            text = "Showing ${uiState.filteredRecipes.size} of ${uiState.totalRecipeCount} offline recipes",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                if (uiState.filteredRecipes.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "No offline recipes fit both remaining ceilings.",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Toggle off \"Fits Budget Ceilings\" or \"Veg Only\" to browse the full catalog.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = uiState.filteredRecipes,
                        key = { "recipe_${it.id}_${it.name}" },
                    ) { recipe ->
                        val fits = recipe.fitsWithinCeilings(
                            remainingCalories = uiState.dailySummary.caloriesRemaining,
                            remainingProteinGrams = uiState.dailySummary.proteinRemaining,
                        )
                        RecipeBalancerCard(
                            recipe = recipe,
                            fitsBothCeilings = fits,
                            onLogOffline = { onLogOfflineRecipe(recipe) },
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun EmptyHistoryCard(onOpenScanner: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "No meals logged today yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Scan a home-cooked meal or tap Offline Recipes to log a balanced option straight to RoomDB.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(onClick = onOpenScanner) {
                Text("Go to Scanner")
            }
        }
    }
}

@Preview(showBackground = true, name = "History — Today's Meals")
@Composable
private fun MealHistoryMealsPreview() {
    RegionalFoodScannerTheme {
        MealHistoryScreen(
            uiState = MockMealHistoryData.mealsTabState(),
            onSelectTab = {},
            onToggleMealExpand = {},
            onDeleteMeal = {},
            onToggleVegetarianOnly = {},
            onToggleWithinCeilings = {},
            onLogOfflineRecipe = {},
            onOpenScanner = {},
            onDismissMessage = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Offline Recipes (Veg)")
@Composable
private fun MealHistoryRecipesPreview() {
    RegionalFoodScannerTheme {
        MealHistoryScreen(
            uiState = MockMealHistoryData.recipesTabState(),
            onSelectTab = {},
            onToggleMealExpand = {},
            onDeleteMeal = {},
            onToggleVegetarianOnly = {},
            onToggleWithinCeilings = {},
            onLogOfflineRecipe = {},
            onOpenScanner = {},
            onDismissMessage = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Empty Day")
@Composable
private fun MealHistoryEmptyPreview() {
    RegionalFoodScannerTheme {
        MealHistoryScreen(
            uiState = MockMealHistoryData.emptyDayState(),
            onSelectTab = {},
            onToggleMealExpand = {},
            onDeleteMeal = {},
            onToggleVegetarianOnly = {},
            onToggleWithinCeilings = {},
            onLogOfflineRecipe = {},
            onOpenScanner = {},
            onDismissMessage = {},
        )
    }
}

@Preview(showBackground = true, name = "History — Dark Mode")
@Composable
private fun MealHistoryDarkPreview() {
    RegionalFoodScannerTheme(darkTheme = true) {
        MealHistoryScreen(
            uiState = MockMealHistoryData.mealsTabState(),
            onSelectTab = {},
            onToggleMealExpand = {},
            onDeleteMeal = {},
            onToggleVegetarianOnly = {},
            onToggleWithinCeilings = {},
            onLogOfflineRecipe = {},
            onOpenScanner = {},
            onDismissMessage = {},
        )
    }
}
