package com.regionalfoodscanner.app.ui.mock

import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.ui.settings.AccountStatus
import com.regionalfoodscanner.app.ui.settings.SettingsUiState

/**
 * Mock UI states for SettingsScreen Compose `@Preview`s.
 */
object MockSettingsData {

    fun anonymousGuestState(): SettingsUiState = SettingsUiState(
        targets = MacroTargets(goal = UserGoal.FAT_LOSS, calories = 1800, proteinGrams = 130.0),
        caloriesInput = "1800",
        proteinInput = "130",
        carbsInput = "165",
        fatsInput = "55",
        fiberInput = "30",
        preferVegetarian = true,
        repeatCacheEnabled = true,
        accountStatus = AccountStatus(
            uid = "anon9382abc123",
            isAnonymous = true,
            linkedEmail = null,
            isCloudAvailable = true,
        ),
    )

    fun linkedAccountState(): SettingsUiState = anonymousGuestState().copy(
        targets = MacroTargets(goal = UserGoal.MUSCLE_GAIN),
        caloriesInput = "2600",
        proteinInput = "165",
        carbsInput = "310",
        fatsInput = "75",
        fiberInput = "35",
        preferVegetarian = false,
        accountStatus = AccountStatus(
            uid = "anon9382abc123",
            isAnonymous = false,
            linkedEmail = "runner@example.com",
            isCloudAvailable = true,
        ),
    )
}
