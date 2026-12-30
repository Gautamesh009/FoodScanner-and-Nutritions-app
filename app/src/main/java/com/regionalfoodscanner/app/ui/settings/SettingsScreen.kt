package com.regionalfoodscanner.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.remote.GoogleSignInHelper
import com.regionalfoodscanner.app.ui.mock.MockSettingsData
import com.regionalfoodscanner.app.ui.theme.RegionalFoodScannerTheme
import kotlinx.coroutines.launch

/**
 * Stateful route connecting [SettingsViewModel] and Credential Manager linking.
 */
@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    SettingsScreen(
        uiState = uiState,
        onSelectGoal = viewModel::selectGoal,
        onCaloriesChanged = viewModel::onCaloriesChanged,
        onProteinChanged = viewModel::onProteinChanged,
        onCarbsChanged = viewModel::onCarbsChanged,
        onFatsChanged = viewModel::onFatsChanged,
        onFiberChanged = viewModel::onFiberChanged,
        onSaveTargets = viewModel::saveCustomTargets,
        onResetTargets = viewModel::resetToGoalDefaults,
        onToggleVegetarian = viewModel::togglePreferVegetarian,
        onToggleRepeatCache = viewModel::toggleRepeatCache,
        onLinkGoogleClick = {
            coroutineScope.launch {
                GoogleSignInHelper.requestGoogleIdToken(context)
                    .onSuccess { idToken -> viewModel.linkGoogleAccount(idToken) }
                    .onFailure { error ->
                        viewModel.reportStatusMessage(
                            error.message ?: "Google Sign-In was cancelled.",
                        )
                    }
            }
        },
        onDismissMessage = viewModel::dismissStatusMessage,
        modifier = modifier,
    )
}

/**
 * Profile, custom daily targets, feature flags, and optional Google Sign-In linking screen.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onSelectGoal: (UserGoal) -> Unit,
    onCaloriesChanged: (String) -> Unit,
    onProteinChanged: (String) -> Unit,
    onCarbsChanged: (String) -> Unit,
    onFatsChanged: (String) -> Unit,
    onFiberChanged: (String) -> Unit,
    onSaveTargets: () -> Unit,
    onResetTargets: () -> Unit,
    onToggleVegetarian: () -> Unit,
    onToggleRepeatCache: () -> Unit,
    onLinkGoogleClick: () -> Unit,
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
                            text = "Profile & Targets",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "DataStore preferences · Optional Google sync",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                AccountCard(
                    status = uiState.accountStatus,
                    isLinking = uiState.isLinkingGoogle,
                    onLinkGoogleClick = onLinkGoogleClick,
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Goal Preset",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserGoal.entries.forEach { goal ->
                            FilterChip(
                                selected = uiState.targets.goal == goal,
                                onClick = { onSelectGoal(goal) },
                                label = { Text(goal.displayName) },
                            )
                        }
                    }
                }
            }

            item {
                CustomTargetsCard(
                    uiState = uiState,
                    onCaloriesChanged = onCaloriesChanged,
                    onProteinChanged = onProteinChanged,
                    onCarbsChanged = onCarbsChanged,
                    onFatsChanged = onFatsChanged,
                    onFiberChanged = onFiberChanged,
                    onSaveTargets = onSaveTargets,
                    onResetTargets = onResetTargets,
                )
            }

            item {
                PreferencesCard(
                    preferVegetarian = uiState.preferVegetarian,
                    repeatCacheEnabled = uiState.repeatCacheEnabled,
                    onToggleVegetarian = onToggleVegetarian,
                    onToggleRepeatCache = onToggleRepeatCache,
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun AccountCard(
    status: AccountStatus,
    isLinking: Boolean,
    onLinkGoogleClick: () -> Unit,
) {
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (status.isAnonymous) {
                        Icons.Outlined.AccountCircle
                    } else {
                        Icons.Outlined.VerifiedUser
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (status.isAnonymous) {
                            "Anonymous Guest Session"
                        } else {
                            status.linkedEmail ?: "Google Linked Account"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "UID: ${status.shortUid}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!status.isCloudAvailable) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Add app/google-services.json to enable Google Sign-In linking.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            } else if (status.isAnonymous) {
                Button(
                    onClick = onLinkGoogleClick,
                    enabled = !isLinking,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isLinking) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Linking Google...")
                    } else {
                        Text("Link Google Account (Keep UID)")
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Your scan quota and history stay linked across devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomTargetsCard(
    uiState: SettingsUiState,
    onCaloriesChanged: (String) -> Unit,
    onProteinChanged: (String) -> Unit,
    onCarbsChanged: (String) -> Unit,
    onFatsChanged: (String) -> Unit,
    onFiberChanged: (String) -> Unit,
    onSaveTargets: () -> Unit,
    onResetTargets: () -> Unit,
) {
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
            Text(
                text = "Custom Daily Targets",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            TargetNumberField("Calories (kcal)", uiState.caloriesInput, onCaloriesChanged)

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TargetNumberField("Protein (g)", uiState.proteinInput, onProteinChanged, Modifier.weight(1f))
                TargetNumberField("Carbs (g)", uiState.carbsInput, onCarbsChanged, Modifier.weight(1f))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TargetNumberField("Fats (g)", uiState.fatsInput, onFatsChanged, Modifier.weight(1f))
                TargetNumberField("Fiber (g)", uiState.fiberInput, onFiberChanged, Modifier.weight(1f))
            }

            uiState.validationError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onResetTargets,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Reset Defaults")
                }
                Button(
                    onClick = onSaveTargets,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Save Targets")
                }
            }
        }
    }
}

@Composable
private fun TargetNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun PreferencesCard(
    preferVegetarian: Boolean,
    repeatCacheEnabled: Boolean,
    onToggleVegetarian: () -> Unit,
    onToggleRepeatCache: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "App Preferences",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            PreferenceSwitchRow(
                title = "Vegetarian Recipes Only",
                subtitle = "Filters offline macro-balancing suggestions to veg meals.",
                checked = preferVegetarian,
                onCheckedChange = { onToggleVegetarian() },
            )

            PreferenceSwitchRow(
                title = "Repeat-Meal Cache (0 tokens)",
                subtitle = "Reuse RoomDB scores for repeated home-cooked meals.",
                checked = repeatCacheEnabled,
                onCheckedChange = { onToggleRepeatCache() },
            )
        }
    }
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Preview(showBackground = true, name = "Settings — Anonymous Guest")
@Composable
private fun SettingsAnonymousPreview() {
    RegionalFoodScannerTheme {
        SettingsScreen(
            uiState = MockSettingsData.anonymousGuestState(),
            onSelectGoal = {},
            onCaloriesChanged = {},
            onProteinChanged = {},
            onCarbsChanged = {},
            onFatsChanged = {},
            onFiberChanged = {},
            onSaveTargets = {},
            onResetTargets = {},
            onToggleVegetarian = {},
            onToggleRepeatCache = {},
            onLinkGoogleClick = {},
            onDismissMessage = {},
        )
    }
}

@Preview(showBackground = true, name = "Settings — Linked Google")
@Composable
private fun SettingsLinkedPreview() {
    RegionalFoodScannerTheme {
        SettingsScreen(
            uiState = MockSettingsData.linkedAccountState(),
            onSelectGoal = {},
            onCaloriesChanged = {},
            onProteinChanged = {},
            onCarbsChanged = {},
            onFatsChanged = {},
            onFiberChanged = {},
            onSaveTargets = {},
            onResetTargets = {},
            onToggleVegetarian = {},
            onToggleRepeatCache = {},
            onLinkGoogleClick = {},
            onDismissMessage = {},
        )
    }
}

@Preview(showBackground = true, name = "Settings — Dark Mode")
@Composable
private fun SettingsDarkPreview() {
    RegionalFoodScannerTheme(darkTheme = true) {
        SettingsScreen(
            uiState = MockSettingsData.anonymousGuestState(),
            onSelectGoal = {},
            onCaloriesChanged = {},
            onProteinChanged = {},
            onCarbsChanged = {},
            onFatsChanged = {},
            onFiberChanged = {},
            onSaveTargets = {},
            onResetTargets = {},
            onToggleVegetarian = {},
            onToggleRepeatCache = {},
            onLinkGoogleClick = {},
            onDismissMessage = {},
        )
    }
}
