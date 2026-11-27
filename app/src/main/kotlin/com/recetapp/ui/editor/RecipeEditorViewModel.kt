package com.recetapp.ui.editor

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import com.recetapp.data.repository.IngredientSaveResult
import com.recetapp.data.repository.RecetAppRepository
import com.recetapp.data.repository.RecipeIngredientDraft
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditableIngredientItem(
    val ingredient: IngredientEntity,
    val amountText: String,
    val unit: MeasurementUnit,
    val isToTaste: Boolean,
)

data class RecipeEditorUiState(
    val isLoading: Boolean = true,
    val isEditing: Boolean = false,
    val title: String = "",
    val description: String = "",
    val baseServings: Int = 2,
    val prepTimeText: String = "10",
    val cookTimeText: String = "20",
    val tags: List<String> = emptyList(),
    val newTagText: String = "",
    val photoPath: String? = null,
    val originalPhotoPath: String? = null,
    val ingredients: List<EditableIngredientItem> = emptyList(),
    val steps: List<String> = listOf(""),
    val errorMessage: String? = null,
    val isSaving: Boolean = false,
)

class RecipeEditorViewModel(
    private val recipeId: Long?,
    private val repository: RecetAppRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(RecipeEditorUiState(isEditing = recipeId != null && recipeId > 0L))
    val uiState: StateFlow<RecipeEditorUiState> = _uiState.asStateFlow()

    val catalogIngredients: StateFlow<List<IngredientEntity>> = repository.observeAllIngredients()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    private var pendingCameraPath: String? = null

    init {
        if (recipeId != null && recipeId > 0L) {
            viewModelScope.launch {
                val existing = repository.getRecipe(recipeId)
                if (existing != null) {
                    val r = existing.recipe
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            isEditing = true,
                            title = r.title,
                            description = r.description,
                            baseServings = r.baseServings.coerceAtLeast(1),
                            prepTimeText = r.prepTimeMin.toString(),
                            cookTimeText = r.cookTimeMin.toString(),
                            tags = r.tags,
                            photoPath = r.photoPath,
                            originalPhotoPath = r.photoPath,
                            ingredients = existing.ingredients.map { rel ->
                                val ri = rel.recipeIngredient
                                EditableIngredientItem(
                                    ingredient = rel.ingredient,
                                    amountText = if (ri.isToTaste) "" else formatEditableAmount(ri.amount),
                                    unit = ri.unit,
                                    isToTaste = ri.isToTaste,
                                )
                            },
                            steps = r.steps.ifEmpty { listOf("") },
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                }
            }
        } else {
            _uiState.update { it.copy(isLoading = false) }
        }
    }

    fun onTitleChange(value: String) = _uiState.update { it.copy(title = value, errorMessage = null) }
    fun onDescriptionChange(value: String) = _uiState.update { it.copy(description = value) }
    fun incrementServings() = _uiState.update { it.copy(baseServings = (it.baseServings + 1).coerceAtMost(99)) }
    fun decrementServings() = _uiState.update { it.copy(baseServings = (it.baseServings - 1).coerceAtLeast(1)) }
    fun onPrepTimeChange(value: String) = _uiState.update { it.copy(prepTimeText = value.filter { c -> c.isDigit() }) }
    fun onCookTimeChange(value: String) = _uiState.update { it.copy(cookTimeText = value.filter { c -> c.isDigit() }) }
    fun onNewTagTextChange(value: String) = _uiState.update { it.copy(newTagText = value) }

    fun addTag() {
        _uiState.update { state ->
            val cleaned = state.newTagText.trim()
            if (cleaned.isEmpty() || state.tags.any { it.equals(cleaned, ignoreCase = true) }) {
                state.copy(newTagText = "")
            } else {
                state.copy(tags = state.tags + cleaned, newTagText = "")
            }
        }
    }

    fun removeTag(tag: String) {
        _uiState.update { it.copy(tags = it.tags - tag) }
    }

    fun prepareTempCameraUri(): Uri {
        val (uri, path) = repository.createTempCameraUri()
        pendingCameraPath = path
        return uri
    }

    fun onCameraResult(success: Boolean) {
        val path = pendingCameraPath ?: return
        pendingCameraPath = null
        if (success) {
            val fileUri = Uri.fromFile(java.io.File(path))
            onPhotoPicked(fileUri, deleteTempPath = path)
        } else {
            repository.deleteLocalFile(path)
        }
    }

    fun onPhotoPicked(uri: Uri, deleteTempPath: String? = null) {
        viewModelScope.launch {
            runCatching { repository.savePhotoFromUri(uri) }
                .onSuccess { newPath ->
                    if (deleteTempPath != null) {
                        repository.deleteLocalFile(deleteTempPath)
                    }
                    val previousUnsaved = _uiState.value.photoPath
                    if (previousUnsaved != null && previousUnsaved != _uiState.value.originalPhotoPath) {
                        repository.deleteLocalFile(previousUnsaved)
                    }
                    _uiState.update { it.copy(photoPath = newPath, errorMessage = null) }
                }
                .onFailure { err ->
                    if (deleteTempPath != null) {
                        repository.deleteLocalFile(deleteTempPath)
                    }
                    _uiState.update { it.copy(errorMessage = err.message ?: "No se pudo guardar la foto.") }
                }
        }
    }

    fun removePhoto() {
        val current = _uiState.value.photoPath
        if (current != null && current != _uiState.value.originalPhotoPath) {
            repository.deleteLocalFile(current)
        }
        _uiState.update { it.copy(photoPath = null) }
    }

    fun addIngredient(ingredient: IngredientEntity) {
        _uiState.update { state ->
            if (state.ingredients.any { it.ingredient.id == ingredient.id }) {
                state
            } else {
                state.copy(
                    ingredients = state.ingredients + EditableIngredientItem(
                        ingredient = ingredient,
                        amountText = "100",
                        unit = MeasurementUnit.G,
                        isToTaste = false,
                    ),
                    errorMessage = null,
                )
            }
        }
    }

    fun updateIngredientAmount(ingredientId: Long, rawAmount: String) {
        val filtered = rawAmount.replace(',', '.').filter { it.isDigit() || it == '.' }
        _uiState.update { state ->
            state.copy(
                ingredients = state.ingredients.map { item ->
                    if (item.ingredient.id == ingredientId) item.copy(amountText = filtered) else item
                },
            )
        }
    }

    fun toggleIngredientUnit(ingredientId: Long) {
        _uiState.update { state ->
            state.copy(
                ingredients = state.ingredients.map { item ->
                    if (item.ingredient.id == ingredientId) {
                        val nextUnit = if (item.unit == MeasurementUnit.G) MeasurementUnit.ML else MeasurementUnit.G
                        item.copy(unit = nextUnit)
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun toggleIngredientToTaste(ingredientId: Long) {
        _uiState.update { state ->
            state.copy(
                ingredients = state.ingredients.map { item ->
                    if (item.ingredient.id == ingredientId) {
                        val next = !item.isToTaste
                        item.copy(
                            isToTaste = next,
                            amountText = if (next) "" else item.amountText.ifBlank { "100" },
                        )
                    } else {
                        item
                    }
                },
            )
        }
    }

    fun removeIngredient(ingredientId: Long) {
        _uiState.update { state ->
            state.copy(ingredients = state.ingredients.filterNot { it.ingredient.id == ingredientId })
        }
    }

    fun createAndAddIngredient(
        rawName: String,
        category: IngredientCategory,
        kcal: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        isPantryBasic: Boolean,
        onResult: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            when (
                val res = repository.saveIngredient(
                    ingredientId = null,
                    rawName = rawName,
                    category = category,
                    customSvgPath = null,
                    kcalPer100 = kcal,
                    proteinPer100 = protein,
                    carbsPer100 = carbs,
                    fatPer100 = fat,
                    isPantryBasic = isPantryBasic,
                )
            ) {
                is IngredientSaveResult.Success -> {
                    repository.getIngredientById(res.id)?.let { addIngredient(it) }
                    onResult(null)
                }

                is IngredientSaveResult.DuplicateName -> {
                    onResult("Ya existe un ingrediente llamado \"${res.existingDisplayName}\".")
                }

                is IngredientSaveResult.ValidationError -> {
                    onResult(res.message)
                }
            }
        }
    }

    fun addStep() {
        _uiState.update { it.copy(steps = it.steps + "") }
    }

    fun updateStep(index: Int, value: String) {
        _uiState.update { state ->
            state.copy(steps = state.steps.mapIndexed { i, old -> if (i == index) value else old })
        }
    }

    fun moveStep(index: Int, delta: Int) {
        _uiState.update { state ->
            val target = index + delta
            if (target !in state.steps.indices) return@update state
            val mutable = state.steps.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            state.copy(steps = mutable)
        }
    }

    fun removeStep(index: Int) {
        _uiState.update { state ->
            val updated = state.steps.filterIndexed { i, _ -> i != index }
            state.copy(steps = updated.ifEmpty { listOf("") })
        }
    }

    fun saveRecipe(onSaved: (Long) -> Unit) {
        val state = _uiState.value
        if (state.title.isBlank()) {
            _uiState.update { it.copy(errorMessage = "El título de la receta es obligatorio.") }
            return
        }
        val invalidAmountItem = state.ingredients.firstOrNull { !it.isToTaste && (it.amountText.toDoubleOrNull() ?: -1.0) < 0.0 }
        if (invalidAmountItem != null) {
            _uiState.update {
                it.copy(errorMessage = "Revisa la cantidad de ${invalidAmountItem.ingredient.displayName}.")
            }
            return
        }

        _uiState.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                repository.saveRecipe(
                    recipeId = recipeId,
                    title = state.title,
                    description = state.description,
                    baseServings = state.baseServings,
                    prepTimeMin = state.prepTimeText.toIntOrNull() ?: 0,
                    cookTimeMin = state.cookTimeText.toIntOrNull() ?: 0,
                    tags = state.tags,
                    steps = state.steps,
                    photoPath = state.photoPath,
                    ingredients = state.ingredients.map { item ->
                        RecipeIngredientDraft(
                            ingredientId = item.ingredient.id,
                            amount = if (item.isToTaste) 0.0 else (item.amountText.toDoubleOrNull() ?: 0.0),
                            unit = item.unit,
                            isToTaste = item.isToTaste,
                        )
                    },
                )
            }.onSuccess { savedId ->
                _uiState.update { it.copy(isSaving = false) }
                onSaved(savedId)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        errorMessage = err.message ?: "Error al guardar la receta.",
                    )
                }
            }
        }
    }

    private fun formatEditableAmount(amount: Double): String {
        return if (amount % 1.0 == 0.0) amount.toInt().toString() else amount.toString()
    }

    class Factory(
        private val recipeId: Long?,
        private val repository: RecetAppRepository,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return RecipeEditorViewModel(recipeId, repository) as T
        }
    }
}
