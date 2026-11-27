package com.recetapp.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.repository.RecetAppRepository
import com.recetapp.domain.NutritionCalculator
import com.recetapp.domain.ScaledRecipeNutrition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeDetailUiState(
    val isLoading: Boolean = true,
    val recipeWithIngredients: RecipeWithIngredients? = null,
    val selectedServings: Int = 1,
    val scaledNutrition: ScaledRecipeNutrition? = null,
    val checkedSteps: Set<Int> = emptySet(),
)

class RecipeDetailViewModel(
    private val recipeId: Long,
    private val repository: RecetAppRepository,
) : ViewModel() {
    private val selectedServingsOverride = MutableStateFlow<Int?>(null)
    private val checkedSteps = MutableStateFlow<Set<Int>>(emptySet())

    val uiState: StateFlow<RecipeDetailUiState> = combine(
        repository.observeRecipe(recipeId).onEach { recipe ->
            if (recipe != null && selectedServingsOverride.value == null) {
                selectedServingsOverride.value = recipe.recipe.baseServings.coerceAtLeast(1)
            }
        },
        selectedServingsOverride,
        checkedSteps,
    ) { recipe, servingsOverride, checked ->
        if (recipe == null) {
            RecipeDetailUiState(
                isLoading = false,
                recipeWithIngredients = null,
            )
        } else {
            val servings = (servingsOverride ?: recipe.recipe.baseServings).coerceAtLeast(1)
            val scaled = NutritionCalculator.calculate(recipe, servings)
            RecipeDetailUiState(
                isLoading = false,
                recipeWithIngredients = recipe,
                selectedServings = servings,
                scaledNutrition = scaled,
                checkedSteps = checked,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipeDetailUiState(),
    )

    fun incrementServings() {
        val current = uiState.value.selectedServings
        selectedServingsOverride.value = (current + 1).coerceAtMost(99)
    }

    fun decrementServings() {
        val current = uiState.value.selectedServings
        selectedServingsOverride.value = (current - 1).coerceAtLeast(1)
    }

    fun toggleStepChecked(index: Int) {
        checkedSteps.update { current ->
            if (index in current) current - index else current + index
        }
    }

    suspend fun exportRecipeJson(): String? {
        return repository.exportSingleRecipeJson(recipeId)
    }

    fun deleteRecipe(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
            onDeleted()
        }
    }

    class Factory(
        private val recipeId: Long,
        private val repository: RecetAppRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecipeDetailViewModel(recipeId, repository) as T
        }
    }
}
