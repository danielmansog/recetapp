package com.recetapp.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.repository.RecetAppRepository
import com.recetapp.domain.IngredientMatcher
import com.recetapp.domain.MatchMode
import com.recetapp.domain.NutritionCalculator
import com.recetapp.domain.RecipeMatchResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

data class SearchMatchCardItem(
    val matchResult: RecipeMatchResult,
    val kcalPerServing: Double,
    val missingSummary: String,
)

data class IngredientSearchUiState(
    val query: String = "",
    val selectedCategory: IngredientCategory? = null,
    val includePantryBasics: Boolean = true,
    val matchMode: MatchMode = MatchMode.EXACT_100,
    val selectedIngredientIds: Set<Long> = emptySet(),
    val pantryBasicsCount: Int = 0,
    val visibleIngredients: List<IngredientEntity> = emptyList(),
    val selectedIngredients: List<IngredientEntity> = emptyList(),
    val results: List<SearchMatchCardItem> = emptyList(),
)

private data class SearchFilterState(
    val query: String = "",
    val selectedCategory: IngredientCategory? = null,
    val includePantryBasics: Boolean = true,
    val matchMode: MatchMode = MatchMode.EXACT_100,
    val selectedIds: Set<Long> = emptySet(),
)

class IngredientSearchViewModel(
    repository: RecetAppRepository,
) : ViewModel() {
    private val filterState = MutableStateFlow(SearchFilterState())

    val uiState: StateFlow<IngredientSearchUiState> = combine(
        repository.observeAllIngredients(),
        repository.observeAllRecipes(),
        filterState,
    ) { allIngredients, allRecipes, filter ->
        val pantryBasics = allIngredients.filter { it.isPantryBasic }
        val pantryBasicIds = pantryBasics.map { it.id }.toSet()

        val trimmed = filter.query.trim().lowercase()
        val visibleIngredients = allIngredients.filter { ing ->
            val matchesCategory = filter.selectedCategory == null || ing.category == filter.selectedCategory
            val matchesQuery = trimmed.isEmpty() || ing.displayName.lowercase().contains(trimmed)
            matchesCategory && matchesQuery
        }

        val selectedEntities = allIngredients.filter { it.id in filter.selectedIds }

        val matchResults = IngredientMatcher.matchRecipes(
            recipes = allRecipes,
            selectedIngredientIds = filter.selectedIds,
            pantryBasicIds = pantryBasicIds,
            includePantryBasics = filter.includePantryBasics,
            mode = filter.matchMode,
            ignoreToTaste = true,
        ).map { result ->
            val nutrition = NutritionCalculator.calculate(
                result.recipeWithIngredients,
                result.recipeWithIngredients.recipe.baseServings,
            )
            SearchMatchCardItem(
                matchResult = result,
                kcalPerServing = nutrition.perServing.kcal,
                missingSummary = IngredientMatcher.formatMissingSummary(result.missingIngredients),
            )
        }

        IngredientSearchUiState(
            query = filter.query,
            selectedCategory = filter.selectedCategory,
            includePantryBasics = filter.includePantryBasics,
            matchMode = filter.matchMode,
            selectedIngredientIds = filter.selectedIds,
            pantryBasicsCount = pantryBasics.size,
            visibleIngredients = visibleIngredients,
            selectedIngredients = selectedEntities,
            results = matchResults,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = IngredientSearchUiState(),
    )

    fun onQueryChange(value: String) = filterState.update { it.copy(query = value) }

    fun onCategorySelected(category: IngredientCategory?) {
        filterState.update {
            it.copy(selectedCategory = if (it.selectedCategory == category) null else category)
        }
    }

    fun onToggleIncludePantryBasics(enabled: Boolean) {
        filterState.update { it.copy(includePantryBasics = enabled) }
    }

    fun onMatchModeSelected(mode: MatchMode) {
        filterState.update { it.copy(matchMode = mode) }
    }

    fun onToggleIngredient(ingredientId: Long) {
        filterState.update { state ->
            val next = if (ingredientId in state.selectedIds) {
                state.selectedIds - ingredientId
            } else {
                state.selectedIds + ingredientId
            }
            state.copy(selectedIds = next)
        }
    }

    fun clearSelection() {
        filterState.update { it.copy(selectedIds = emptySet()) }
    }

    class Factory(private val repository: RecetAppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return IngredientSearchViewModel(repository) as T
        }
    }
}
