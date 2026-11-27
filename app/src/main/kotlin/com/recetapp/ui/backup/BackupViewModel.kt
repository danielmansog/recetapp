package com.recetapp.ui.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.recetapp.data.repository.RecetAppRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class BackupUiState(
    val jsonInput: String = "",
    val recipesCount: Int = 0,
    val ingredientsCount: Int = 0,
    val isBusy: Boolean = false,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val lastImportedSingleRecipeId: Long? = null,
)

class BackupViewModel(
    private val repository: RecetAppRepository,
) : ViewModel() {
    private data class InternalState(
        val jsonInput: String = "",
        val isBusy: Boolean = false,
        val statusMessage: String? = null,
        val errorMessage: String? = null,
        val lastImportedSingleRecipeId: Long? = null,
    )

    private val internalState = MutableStateFlow(InternalState())

    val uiState: StateFlow<BackupUiState> = combine(
        repository.observeAllRecipes(),
        repository.observeAllIngredients(),
        internalState,
    ) { recipes, ingredients, state ->
        BackupUiState(
            jsonInput = state.jsonInput,
            recipesCount = recipes.size,
            ingredientsCount = ingredients.size,
            isBusy = state.isBusy,
            statusMessage = state.statusMessage,
            errorMessage = state.errorMessage,
            lastImportedSingleRecipeId = state.lastImportedSingleRecipeId,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BackupUiState(),
    )

    fun onJsonInputChange(value: String) {
        internalState.update { it.copy(jsonInput = value, errorMessage = null) }
    }

    fun clearMessages() {
        internalState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun importFromInput() {
        val raw = internalState.value.jsonInput
        importRawJson(raw)
    }

    fun importFromUri(contentResolver: ContentResolver, uri: Uri) {
        internalState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            val readResult = withContext(Dispatchers.IO) {
                runCatching {
                    contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                        ?: throw IllegalArgumentException("No se pudo leer el archivo seleccionado.")
                }
            }
            readResult.onSuccess { text ->
                importRawJson(text)
            }.onFailure { err ->
                internalState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Error al abrir el archivo.",
                    )
                }
            }
        }
    }

    private fun importRawJson(raw: String) {
        internalState.update {
            it.copy(
                isBusy = true,
                statusMessage = null,
                errorMessage = null,
                lastImportedSingleRecipeId = null,
            )
        }
        viewModelScope.launch {
            runCatching { repository.importFromJson(raw) }
                .onSuccess { result ->
                    val recipeLabel = if (result.importedRecipesCount == 1) "1 receta" else "${result.importedRecipesCount} recetas"
                    val ingLabel = if (result.createdIngredientsCount == 1) "1 ingrediente nuevo" else "${result.createdIngredientsCount} ingredientes nuevos"
                    val message = if (result.createdIngredientsCount > 0) {
                        "Importado: $recipeLabel y $ingLabel."
                    } else {
                        "Importado: $recipeLabel."
                    }
                    internalState.update {
                        it.copy(
                            isBusy = false,
                            jsonInput = "",
                            statusMessage = message,
                            lastImportedSingleRecipeId = result.importedRecipeIds.singleOrNull(),
                        )
                    }
                }
                .onFailure { err ->
                    internalState.update {
                        it.copy(
                            isBusy = false,
                            errorMessage = err.message ?: "No se pudo importar el JSON.",
                        )
                    }
                }
        }
    }

    fun exportFullBackupToUri(contentResolver: ContentResolver, uri: Uri) {
        internalState.update { it.copy(isBusy = true, statusMessage = null, errorMessage = null) }
        viewModelScope.launch {
            runCatching {
                val json = repository.exportFullBackupJson()
                withContext(Dispatchers.IO) {
                    contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { writer ->
                        writer.write(json)
                    } ?: throw IllegalStateException("No se pudo escribir en el archivo.")
                }
            }.onSuccess {
                internalState.update {
                    it.copy(
                        isBusy = false,
                        statusMessage = "Copia de seguridad exportada correctamente.",
                    )
                }
            }.onFailure { err ->
                internalState.update {
                    it.copy(
                        isBusy = false,
                        errorMessage = err.message ?: "Error al exportar la copia de seguridad.",
                    )
                }
            }
        }
    }

    class Factory(private val repository: RecetAppRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return BackupViewModel(repository) as T
        }
    }
}
