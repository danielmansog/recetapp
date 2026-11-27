package com.recetapp.ui.pantry

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.repository.IngredientDeleteResult
import com.recetapp.data.repository.IngredientSaveResult
import com.recetapp.data.repository.RecetAppRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface PantryFilter {
    data object All : PantryFilter
    data object BasicsOnly : PantryFilter
    data class ByCategory(val category: IngredientCategory) : PantryFilter
}

data class PantryUiState(
    val query: String = "",
    val filter: PantryFilter = PantryFilter.All,
    val ingredients: List<IngredientEntity> = emptyList(),
    val totalCount: Int = 0,
    val basicsCount: Int = 0,
    val feedbackMessage: String? = null,
)

class PantryViewModel(
    private val repository: RecetAppRepository,
) : ViewModel() {
    private val queryFlow = MutableStateFlow("")
    private val filterFlow = MutableStateFlow<PantryFilter>(PantryFilter.All)
    private val feedbackFlow = MutableStateFlow<String?>(null)

    val uiState: StateFlow<PantryUiState> = combine(
        repository.observeAllIngredients(),
        queryFlow,
        filterFlow,
        feedbackFlow,
    ) { all, query, filter, feedback ->
        val trimmed = query.trim().lowercase()
        val filtered = all.filter { ing ->
            val matchesFilter = when (filter) {
                PantryFilter.All -> true
                PantryFilter.BasicsOnly -> ing.isPantryBasic
                is PantryFilter.ByCategory -> ing.category == filter.category
            }
            val matchesQuery = trimmed.isEmpty() || ing.displayName.lowercase().contains(trimmed)
            matchesFilter && matchesQuery
        }
        PantryUiState(
            query = query,
            filter = filter,
            ingredients = filtered,
            totalCount = all.size,
            basicsCount = all.count { it.isPantryBasic },
            feedbackMessage = feedback,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PantryUiState(),
    )

    fun onQueryChange(value: String) {
        queryFlow.value = value
    }

    fun onFilterChange(filter: PantryFilter) {
        filterFlow.value = filter
    }

    fun clearFeedback() {
        feedbackFlow.value = null
    }

    fun togglePantryBasic(ingredient: IngredientEntity) {
        viewModelScope.launch {
            repository.togglePantryBasic(ingredient.id, !ingredient.isPantryBasic)
        }
    }

    fun saveIngredient(
        ingredientId: Long?,
        rawName: String,
        category: IngredientCategory,
        customSvgPath: String?,
        kcal: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        isPantryBasic: Boolean,
        onComplete: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            when (
                val res = repository.saveIngredient(
                    ingredientId = ingredientId,
                    rawName = rawName,
                    category = category,
                    customSvgPath = customSvgPath,
                    kcalPer100 = kcal,
                    proteinPer100 = protein,
                    carbsPer100 = carbs,
                    fatPer100 = fat,
                    isPantryBasic = isPantryBasic,
                )
            ) {
                is IngredientSaveResult.Success -> onComplete(null)
                is IngredientSaveResult.DuplicateName -> onComplete(
                    "Ya existe un ingrediente con ese nombre (${res.existingDisplayName}).",
                )
                is IngredientSaveResult.ValidationError -> onComplete(res.message)
            }
        }
    }

    fun deleteIngredient(ingredient: IngredientEntity, onComplete: (String?) -> Unit) {
        viewModelScope.launch {
            when (val res = repository.deleteIngredient(ingredient)) {
                IngredientDeleteResult.Deleted -> {
                    feedbackFlow.value = "${ingredient.displayName} eliminado."
                    onComplete(null)
                }

                is IngredientDeleteResult.InUse -> {
                    val count = res.recipeCount
                    val label = if (count == 1) "1 receta" else "$count recetas"
                    onComplete("No se puede eliminar porque está en uso en $label.")
                }
            }
        }
    }

    suspend fun importSvg(uri: Uri): Result<String> {
        return runCatching { repository.saveSvgFromUri(uri) }
    }

    fun deleteLocalFileIfUnused(path: String?, originalPath: String?) {
        if (path != null && path != originalPath) {
            repository.deleteLocalFile(path)
        }
    }

    class Factory(private val repository: RecetAppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return PantryViewModel(repository) as T
        }
    }
}
