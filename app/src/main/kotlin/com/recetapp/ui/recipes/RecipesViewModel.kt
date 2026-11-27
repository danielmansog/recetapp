package com.recetapp.ui.recipes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.repository.RecetAppRepository
import com.recetapp.domain.NutritionCalculator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class RecipeCardItem(
    val recipeWithIngredients: RecipeWithIngredients,
    val kcalPerServing: Double,
    val proteinPerServing: Double,
)

data class RecipesUiState(
    val query: String = "",
    val selectedTag: String? = null,
    val availableTags: List<String> = emptyList(),
    val recipes: List<RecipeCardItem> = emptyList(),
    val totalRecipesCount: Int = 0,
)

class RecipesViewModel(
    repository: RecetAppRepository,
) : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    private val selectedTag = MutableStateFlow<String?>(null)

    val uiState: StateFlow<RecipesUiState> = combine(
        repository.observeAllRecipes(),
        searchQuery,
        selectedTag,
    ) { allRecipes, query, tag ->
        val tags = allRecipes
            .flatMap { it.recipe.tags }
            .distinct()
            .sorted()

        val trimmedQuery = query.trim().lowercase()
        val filtered = allRecipes.filter { item ->
            val recipe = item.recipe
            val matchesTag = tag == null || recipe.tags.any { it.equals(tag, ignoreCase = true) }
            val matchesQuery = trimmedQuery.isEmpty() ||
                recipe.title.lowercase().contains(trimmedQuery) ||
                recipe.description.lowercase().contains(trimmedQuery) ||
                recipe.tags.any { it.lowercase().contains(trimmedQuery) }
            matchesTag && matchesQuery
        }.map { item ->
            val nutrition = NutritionCalculator.calculate(item, item.recipe.baseServings)
            RecipeCardItem(
                recipeWithIngredients = item,
                kcalPerServing = nutrition.perServing.kcal,
                proteinPerServing = nutrition.perServing.protein,
            )
        }

        RecipesUiState(
            query = query,
            selectedTag = tag,
            availableTags = tags,
            recipes = filtered,
            totalRecipesCount = allRecipes.size,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState(),
    )

    fun onQueryChange(value: String) {
        searchQuery.value = value
    }

    fun onTagSelected(tag: String?) {
        selectedTag.value = if (selectedTag.value == tag) null else tag
    }

    class Factory(private val repository: RecetAppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecipesViewModel(repository) as T
        }
    }
}
