package com.regionalfoodscanner.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.regionalfoodscanner.app.data.model.MacroTargets
import com.regionalfoodscanner.app.data.model.UserGoal
import com.regionalfoodscanner.app.data.remote.FirebaseAuthManager
import com.regionalfoodscanner.app.data.repository.FoodScannerRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Snapshot of the user's Firebase auth state shown in the Account card.
 */
data class AccountStatus(
    val uid: String? = null,
    val isAnonymous: Boolean = true,
    val linkedEmail: String? = null,
    val isCloudAvailable: Boolean = false,
) {
    val shortUid: String
        get() = uid?.take(8)?.plus("…") ?: "Offline mode"
}

/**
 * Abstraction over Firebase auth linking so SettingsViewModel stays JVM unit-testable.
 */
interface AccountLinker {
    fun currentStatus(): AccountStatus
    suspend fun linkWithGoogleIdToken(idToken: String): Result<AccountStatus>
}

class FirebaseAccountLinker(
    private val authManager: FirebaseAuthManager,
    private val isCloudAvailable: () -> Boolean,
) : AccountLinker {
    override fun currentStatus(): AccountStatus {
        if (!isCloudAvailable()) return AccountStatus(isCloudAvailable = false)
        val user = authManager.currentUser
        return AccountStatus(
            uid = user?.uid,
            isAnonymous = user?.isAnonymous ?: true,
            linkedEmail = user?.email,
            isCloudAvailable = true,
        )
    }

    override suspend fun linkWithGoogleIdToken(idToken: String): Result<AccountStatus> {
        if (!isCloudAvailable()) {
            return Result.failure(IllegalStateException("Firebase is not configured yet."))
        }
        return authManager.linkWithGoogleIdToken(idToken).map { user ->
            AccountStatus(
                uid = user.uid,
                isAnonymous = user.isAnonymous,
                linkedEmail = user.email,
                isCloudAvailable = true,
            )
        }
    }
}

/**
 * Pure validation rules for user-edited daily calorie and macro ceilings.
 */
object MacroTargetsValidator {
    val CALORIES_RANGE = 1000..6000
    val PROTEIN_RANGE = 30..350
    val CARBS_RANGE = 30..700
    val FATS_RANGE = 20..250
    val FIBER_RANGE = 10..100

    fun validate(
        goal: UserGoal,
        caloriesText: String,
        proteinText: String,
        carbsText: String,
        fatsText: String,
        fiberText: String,
    ): Result<MacroTargets> {
        val calories = caloriesText.toIntOrNull()
        val protein = proteinText.toIntOrNull()
        val carbs = carbsText.toIntOrNull()
        val fats = fatsText.toIntOrNull()
        val fiber = fiberText.toIntOrNull()

        return when {
            calories == null || calories !in CALORIES_RANGE ->
                Result.failure(IllegalArgumentException("Calories must be between ${CALORIES_RANGE.first} and ${CALORIES_RANGE.last} kcal."))
            protein == null || protein !in PROTEIN_RANGE ->
                Result.failure(IllegalArgumentException("Protein must be between ${PROTEIN_RANGE.first} and ${PROTEIN_RANGE.last} g."))
            carbs == null || carbs !in CARBS_RANGE ->
                Result.failure(IllegalArgumentException("Carbs must be between ${CARBS_RANGE.first} and ${CARBS_RANGE.last} g."))
            fats == null || fats !in FATS_RANGE ->
                Result.failure(IllegalArgumentException("Fats must be between ${FATS_RANGE.first} and ${FATS_RANGE.last} g."))
            fiber == null || fiber !in FIBER_RANGE ->
                Result.failure(IllegalArgumentException("Fiber must be between ${FIBER_RANGE.first} and ${FIBER_RANGE.last} g."))
            else -> Result.success(
                MacroTargets(
                    goal = goal,
                    calories = calories,
                    proteinGrams = protein.toDouble(),
                    carbsGrams = carbs.toDouble(),
                    fatsGrams = fats.toDouble(),
                    fiberGrams = fiber.toDouble(),
                ),
            )
        }
    }
}

data class SettingsUiState(
    val targets: MacroTargets = MacroTargets(),
    val caloriesInput: String = MacroTargets().calories.toString(),
    val proteinInput: String = MacroTargets().proteinGrams.roundToInt().toString(),
    val carbsInput: String = MacroTargets().carbsGrams.roundToInt().toString(),
    val fatsInput: String = MacroTargets().fatsGrams.roundToInt().toString(),
    val fiberInput: String = MacroTargets().fiberGrams.roundToInt().toString(),
    val preferVegetarian: Boolean = false,
    val repeatCacheEnabled: Boolean = true,
    val accountStatus: AccountStatus = AccountStatus(),
    val isLinkingGoogle: Boolean = false,
    val validationError: String? = null,
    val statusMessage: String? = null,
)

class SettingsViewModel(
    private val repository: FoodScannerRepository,
    private val accountLinker: AccountLinker,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(accountStatus = accountLinker.currentStatus()),
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        observePreferences()
    }

    private fun observePreferences() {
        viewModelScope.launch {
            combine(
                repository.observeMacroTargets(),
                repository.observePreferVegetarian(),
                repository.observeRepeatCacheEnabled(),
            ) { targets, vegOnly, cacheEnabled ->
                Triple(targets, vegOnly, cacheEnabled)
            }.collect { (targets, vegOnly, cacheEnabled) ->
                _uiState.update { state ->
                    state.copy(
                        targets = targets,
                        caloriesInput = targets.calories.toString(),
                        proteinInput = targets.proteinGrams.roundToInt().toString(),
                        carbsInput = targets.carbsGrams.roundToInt().toString(),
                        fatsInput = targets.fatsGrams.roundToInt().toString(),
                        fiberInput = targets.fiberGrams.roundToInt().toString(),
                        preferVegetarian = vegOnly,
                        repeatCacheEnabled = cacheEnabled,
                        accountStatus = accountLinker.currentStatus(),
                    )
                }
            }
        }
    }

    fun selectGoal(goal: UserGoal) {
        viewModelScope.launch {
            repository.updateGoal(goal)
            _uiState.update {
                it.copy(
                    validationError = null,
                    statusMessage = "Switched goal to ${goal.displayName} defaults",
                )
            }
        }
    }

    fun onCaloriesChanged(value: String) = updateInput { it.copy(caloriesInput = value.filter(Char::isDigit).take(4), validationError = null) }
    fun onProteinChanged(value: String) = updateInput { it.copy(proteinInput = value.filter(Char::isDigit).take(3), validationError = null) }
    fun onCarbsChanged(value: String) = updateInput { it.copy(carbsInput = value.filter(Char::isDigit).take(3), validationError = null) }
    fun onFatsChanged(value: String) = updateInput { it.copy(fatsInput = value.filter(Char::isDigit).take(3), validationError = null) }
    fun onFiberChanged(value: String) = updateInput { it.copy(fiberInput = value.filter(Char::isDigit).take(3), validationError = null) }

    fun saveCustomTargets() {
        val state = _uiState.value
        MacroTargetsValidator.validate(
            goal = state.targets.goal,
            caloriesText = state.caloriesInput,
            proteinText = state.proteinInput,
            carbsText = state.carbsInput,
            fatsText = state.fatsInput,
            fiberText = state.fiberInput,
        ).onSuccess { validated ->
            viewModelScope.launch {
                repository.updateCustomTargets(validated)
                _uiState.update {
                    it.copy(
                        validationError = null,
                        statusMessage = "Saved daily targets (${validated.calories} kcal · ${validated.proteinGrams.roundToInt()}g protein)",
                    )
                }
            }
        }.onFailure { error ->
            _uiState.update { it.copy(validationError = error.message) }
        }
    }

    fun resetToGoalDefaults() {
        selectGoal(_uiState.value.targets.goal)
    }

    fun togglePreferVegetarian() {
        val next = !_uiState.value.preferVegetarian
        viewModelScope.launch {
            repository.setPreferVegetarian(next)
        }
    }

    fun toggleRepeatCache() {
        val next = !_uiState.value.repeatCacheEnabled
        viewModelScope.launch {
            repository.setRepeatCacheEnabled(next)
        }
    }

    fun linkGoogleAccount(googleIdToken: String) {
        if (_uiState.value.isLinkingGoogle || !_uiState.value.accountStatus.isAnonymous) return
        _uiState.update { it.copy(isLinkingGoogle = true, statusMessage = null) }

        viewModelScope.launch {
            accountLinker.linkWithGoogleIdToken(googleIdToken)
                .onSuccess { updated ->
                    _uiState.update {
                        it.copy(
                            isLinkingGoogle = false,
                            accountStatus = updated,
                            statusMessage = "Linked Google account (${updated.linkedEmail ?: "active"})",
                        )
                    }
                }
                .onFailure { error ->
                    _uiState.update {
                        it.copy(
                            isLinkingGoogle = false,
                            statusMessage = error.message ?: "Google account linking failed.",
                        )
                    }
                }
        }
    }

    fun reportStatusMessage(message: String) {
        _uiState.update { it.copy(statusMessage = message) }
    }

    fun dismissStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun updateInput(transform: (SettingsUiState) -> SettingsUiState) {
        _uiState.update(transform)
    }

    class Factory(
        private val repository: FoodScannerRepository,
        private val accountLinker: AccountLinker,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository, accountLinker) as T
        }
    }
}
