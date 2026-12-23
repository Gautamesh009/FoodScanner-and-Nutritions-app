package com.regionalfoodscanner.app.ui.review

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.regionalfoodscanner.app.data.model.ConfirmedIngredient
import com.regionalfoodscanner.app.data.model.DailyMacroSummary
import com.regionalfoodscanner.app.data.model.MealScoreResponse
import com.regionalfoodscanner.app.data.model.MealSource
import com.regionalfoodscanner.app.data.model.RecipeSuggestion
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Displays today's RoomDB Calories & Protein Consumed vs. Remaining ceilings.
 */
@Composable
fun DailyBudgetCard(
    summary: DailyMacroSummary,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Today's Macro Budget",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "${summary.mealsLoggedCount} logged",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            BudgetProgressRow(
                label = "Calories",
                consumedText = "${summary.caloriesConsumed} kcal",
                remainingText = "${summary.caloriesRemaining} kcal left",
                progress = summary.calorieProgress,
                isPrimary = true,
            )

            BudgetProgressRow(
                label = "Protein",
                consumedText = "${summary.proteinConsumed.roundToInt()} g",
                remainingText = "${summary.proteinRemaining.roundToInt()} g left",
                progress = summary.proteinProgress,
                isPrimary = false,
            )
        }
    }
}

@Composable
private fun BudgetProgressRow(
    label: String,
    consumedText: String,
    remainingText: String,
    progress: Float,
    isPrimary: Boolean,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        label = "${label}Progress",
    )
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "$label · $consumedText consumed",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = remainingText,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = if (isPrimary) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.secondary
                },
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(99.dp)),
            color = if (isPrimary) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.secondary
            },
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        )
    }
}

/**
 * Interactive Step 2 ingredient card. All gram steppers and removals run locally
 * with zero cloud calls. Highlights inferred cooking fats (`isHiddenEstimate`).
 */
@Composable
fun IngredientRowCard(
    ingredient: ConfirmedIngredient,
    enabled: Boolean,
    onUpdateGrams: (Int) -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showGramsDialog by remember(ingredient.id) { mutableStateOf(false) }

    if (showGramsDialog) {
        EditGramsDialog(
            ingredientName = ingredient.name,
            initialGrams = ingredient.grams,
            onDismiss = { showGramsDialog = false },
            onConfirm = { newGrams ->
                showGramsDialog = false
                onUpdateGrams(newGrams)
            },
        )
    }

    val containerColor = if (ingredient.isHiddenEstimate) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ingredient.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                    )
                    if (ingredient.isHiddenEstimate) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.WarningAmber,
                                contentDescription = "Hidden fat estimate",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.tertiary,
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Estimated hidden fat — verify quantity",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    } else if (ingredient.wasUserEdited) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Edited locally",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                IconButton(
                    onClick = onRemove,
                    enabled = enabled,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove ${ingredient.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            val step = if (ingredient.isHiddenEstimate) 5 else 10
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { onUpdateGrams((ingredient.grams - step).coerceAtLeast(1)) },
                        enabled = enabled && ingredient.grams > 1,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Remove,
                            contentDescription = "Decrease grams",
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    Surface(
                        onClick = { showGramsDialog = true },
                        enabled = enabled,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = "${ingredient.grams} g",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit grams directly",
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    FilledTonalIconButton(
                        onClick = { onUpdateGrams(ingredient.grams + step) },
                        enabled = enabled,
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Increase grams",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = "±${step}g step",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Step 3 result card displaying structured JSON macros, 1.0–5.0 goal score,
 * and one actionable improvement tip.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MealScoreCard(
    score: MealScoreResponse,
    source: MealSource?,
    modifier: Modifier = Modifier,
) {
    val scoreText = String.format(Locale.US, "%.1f", score.goalScore)
    val badgeColor = when {
        score.goalScore >= 4.0 -> MaterialTheme.colorScheme.primaryContainer
        score.goalScore >= 3.0 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.tertiaryContainer
    }
    val badgeContent = when {
        score.goalScore >= 4.0 -> MaterialTheme.colorScheme.onPrimaryContainer
        score.goalScore >= 3.0 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onTertiaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Goal Rating",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (source != null) {
                        Text(
                            text = source.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Surface(
                    color = badgeColor,
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(
                        text = "$scoreText / 5.0",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = badgeContent,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MacroPill(label = "Calories", value = "${score.calories} kcal")
                MacroPill(label = "Protein", value = "${score.proteinGrams.roundToInt()}g")
                MacroPill(label = "Carbs", value = "${score.carbsGrams.roundToInt()}g")
                MacroPill(label = "Fats", value = "${score.fatsGrams.roundToInt()}g")
                MacroPill(label = "Fiber", value = "${score.fiberGrams.roundToInt()}g")
            }

            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = score.actionableTip,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun MacroPill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(10.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

/**
 * Offline RoomDB recipe card guaranteed to fit both remaining calorie & protein ceilings.
 */
@Composable
fun OfflineSuggestionCard(
    recipe: RecipeSuggestion,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = recipe.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (recipe.isVegetarian) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f)
                    },
                ) {
                    Text(
                        text = if (recipe.isVegetarian) "Veg" else "Non-Veg",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (recipe.isVegetarian) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MetaItem(icon = Icons.Outlined.LocalFireDepartment, text = "${recipe.calories} kcal")
                MetaItem(icon = Icons.Outlined.Restaurant, text = "${recipe.proteinGrams.roundToInt()}g protein")
                MetaItem(icon = Icons.Outlined.Schedule, text = "${recipe.prepMinutes}m")
            }
            Text(
                text = recipe.keyIngredients.joinToString(", "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MetaItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/**
 * Alert banner shown when Gemini Flash inferred hidden cooking fats (ghee/oil).
 */
@Composable
fun HiddenFatNoticeBanner(
    hiddenItemCount: Int,
    modifier: Modifier = Modifier,
) {
    val label = if (hiddenItemCount == 1) {
        "1 inferred hidden fat item — confirm ghee/tadka oil before rating."
    } else {
        "$hiddenItemCount inferred hidden fat items — confirm quantities before rating."
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
    }
}

private data class QuickIngredientPreset(
    val name: String,
    val grams: Int,
    val isHiddenFat: Boolean,
)

private val commonRegionalPresets = listOf(
    QuickIngredientPreset("Ghee", 5, isHiddenFat = true),
    QuickIngredientPreset("Tadka Oil", 10, isHiddenFat = true),
    QuickIngredientPreset("Curd", 100, isHiddenFat = false),
    QuickIngredientPreset("Phulka", 35, isHiddenFat = false),
    QuickIngredientPreset("Boiled Egg", 50, isHiddenFat = false),
    QuickIngredientPreset("Paneer", 50, isHiddenFat = false),
)

/**
 * Local-only modal dialog to add a missing item (Step 2) without cloud calls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddIngredientDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, grams: Int, isHiddenFat: Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var gramsText by remember { mutableStateOf("50") }
    var isHiddenFat by remember { mutableStateOf(false) }
    val parsedGrams = gramsText.toIntOrNull() ?: 0
    val isValid = name.isNotBlank() && parsedGrams > 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Missing Ingredient") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick add",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    commonRegionalPresets.forEach { preset ->
                        SuggestionChip(
                            onClick = {
                                name = preset.name
                                gramsText = preset.grams.toString()
                                isHiddenFat = preset.isHiddenFat
                            },
                            label = {
                                Text(
                                    text = "${preset.name} (${preset.grams}g)",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                        )
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Ingredient name") },
                    placeholder = { Text("e.g., Ghee, Curd, Boiled Egg") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Weight (grams)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = isHiddenFat,
                        onCheckedChange = { isHiddenFat = it },
                    )
                    Text(
                        text = "Hidden cooking fat (ghee / oil / butter)",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(name, parsedGrams, isHiddenFat) },
                enabled = isValid,
            ) {
                Text("Add Locally")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

/**
 * Direct numeric gram entry modal so users don't need repeated stepper taps.
 */
@Composable
private fun EditGramsDialog(
    ingredientName: String,
    initialGrams: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var gramsText by remember(initialGrams) { mutableStateOf(initialGrams.toString()) }
    val parsedGrams = gramsText.toIntOrNull() ?: 0
    val isValid = parsedGrams in 1..1500

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Portion") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = ingredientName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                )
                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter(Char::isDigit).take(4) },
                    label = { Text("Weight (grams)") },
                    supportingText = { Text("1 – 1500 g · local edit (0 tokens)") },
                    isError = gramsText.isNotEmpty() && !isValid,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(parsedGrams) },
                enabled = isValid,
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
