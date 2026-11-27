package com.recetapp.data.repository

import android.net.Uri
import androidx.room.withTransaction
import com.recetapp.data.json.ParsedJsonPayload
import com.recetapp.data.json.RecipeJsonSerializer
import com.recetapp.data.json.RecipeTransferDto
import com.recetapp.data.local.RecetAppDatabase
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import com.recetapp.data.storage.LocalFileStorage
import com.recetapp.domain.IngredientNameNormalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

sealed interface IngredientSaveResult {
    data class Success(val id: Long) : IngredientSaveResult
    data class DuplicateName(val existingDisplayName: String) : IngredientSaveResult
    data class ValidationError(val message: String) : IngredientSaveResult
}

sealed interface IngredientDeleteResult {
    data object Deleted : IngredientDeleteResult
    data class InUse(val recipeCount: Int) : IngredientDeleteResult
}

data class ImportResult(
    val importedRecipeIds: List<Long>,
    val importedRecipesCount: Int,
    val createdIngredientsCount: Int,
)

data class RecipeIngredientDraft(
    val ingredientId: Long,
    val amount: Double,
    val unit: MeasurementUnit,
    val isToTaste: Boolean,
)

class RecetAppRepository(
    private val database: RecetAppDatabase,
    private val fileStorage: LocalFileStorage,
) {
    private val recipeDao = database.recipeDao()
    private val ingredientDao = database.ingredientDao()

    fun observeAllRecipes(): Flow<List<RecipeWithIngredients>> = recipeDao.observeAllWithIngredients()

    fun observeRecipe(recipeId: Long): Flow<RecipeWithIngredients?> = recipeDao.observeByIdWithIngredients(recipeId)

    suspend fun getRecipe(recipeId: Long): RecipeWithIngredients? = recipeDao.getByIdWithIngredients(recipeId)

    fun observeAllIngredients(): Flow<List<IngredientEntity>> = ingredientDao.observeAll()

    fun observePantryBasics(): Flow<List<IngredientEntity>> = ingredientDao.observePantryBasics()

    suspend fun getIngredientById(id: Long): IngredientEntity? = ingredientDao.getById(id)

    suspend fun saveRecipe(
        recipeId: Long?,
        title: String,
        description: String,
        baseServings: Int,
        prepTimeMin: Int,
        cookTimeMin: Int,
        tags: List<String>,
        steps: List<String>,
        photoPath: String?,
        ingredients: List<RecipeIngredientDraft>,
    ): Long = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val existing = if (recipeId != null && recipeId > 0L) recipeDao.getByIdWithIngredients(recipeId) else null
        val oldPhotoPath = existing?.recipe?.photoPath

        val entity = RecipeEntity(
            id = existing?.recipe?.id ?: 0L,
            title = title.trim(),
            description = description.trim(),
            baseServings = baseServings.coerceAtLeast(1),
            prepTimeMin = prepTimeMin.coerceAtLeast(0),
            cookTimeMin = cookTimeMin.coerceAtLeast(0),
            steps = steps.map { it.trim() }.filter { it.isNotEmpty() },
            tags = tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            photoPath = photoPath,
            createdAt = existing?.recipe?.createdAt ?: now,
            updatedAt = now,
        )

        val ingredientEntities = ingredients.map { draft ->
            RecipeIngredientEntity(
                recipeId = entity.id,
                ingredientId = draft.ingredientId,
                amount = if (draft.isToTaste) 0.0 else draft.amount.coerceAtLeast(0.0),
                unit = draft.unit,
                isToTaste = draft.isToTaste,
            )
        }

        val savedId = recipeDao.saveRecipeWithIngredients(entity, ingredientEntities)

        if (oldPhotoPath != null && oldPhotoPath != photoPath) {
            fileStorage.deleteFileIfExists(oldPhotoPath)
        }
        savedId
    }

    suspend fun deleteRecipe(recipeId: Long) = withContext(Dispatchers.IO) {
        val existing = recipeDao.getByIdWithIngredients(recipeId) ?: return@withContext
        recipeDao.deleteRecipeById(recipeId)
        fileStorage.deleteFileIfExists(existing.recipe.photoPath)
    }

    suspend fun saveIngredient(
        ingredientId: Long?,
        rawName: String,
        category: IngredientCategory,
        customSvgPath: String?,
        kcalPer100: Double,
        proteinPer100: Double,
        carbsPer100: Double,
        fatPer100: Double,
        isPantryBasic: Boolean,
    ): IngredientSaveResult = withContext(Dispatchers.IO) {
        val normalized = IngredientNameNormalizer.normalize(rawName)
        if (normalized.isBlank()) {
            return@withContext IngredientSaveResult.ValidationError("El nombre del ingrediente no puede estar vacío.")
        }
        val displayName = IngredientNameNormalizer.formatDisplayName(rawName)

        val duplicate = ingredientDao.getByNormalizedName(normalized)
        if (duplicate != null && duplicate.id != (ingredientId ?: 0L)) {
            return@withContext IngredientSaveResult.DuplicateName(duplicate.displayName)
        }

        val existing = if (ingredientId != null && ingredientId > 0L) ingredientDao.getById(ingredientId) else null
        val oldSvgPath = existing?.customSvgPath

        val entity = IngredientEntity(
            id = existing?.id ?: 0L,
            name = normalized,
            displayName = displayName,
            category = category,
            customSvgPath = customSvgPath,
            kcalPer100 = kcalPer100.coerceAtLeast(0.0),
            proteinPer100 = proteinPer100.coerceAtLeast(0.0),
            carbsPer100 = carbsPer100.coerceAtLeast(0.0),
            fatPer100 = fatPer100.coerceAtLeast(0.0),
            isPantryBasic = isPantryBasic,
        )

        val savedId = if (entity.id == 0L) {
            ingredientDao.insert(entity)
        } else {
            ingredientDao.update(entity)
            entity.id
        }

        if (oldSvgPath != null && oldSvgPath != customSvgPath) {
            fileStorage.deleteFileIfExists(oldSvgPath)
        }

        IngredientSaveResult.Success(savedId)
    }

    suspend fun togglePantryBasic(id: Long, isPantryBasic: Boolean) = withContext(Dispatchers.IO) {
        ingredientDao.updatePantryBasic(id, isPantryBasic)
    }

    suspend fun deleteIngredient(ingredient: IngredientEntity): IngredientDeleteResult = withContext(Dispatchers.IO) {
        val usages = ingredientDao.countRecipeUsages(ingredient.id)
        if (usages > 0) {
            return@withContext IngredientDeleteResult.InUse(usages)
        }
        ingredientDao.delete(ingredient)
        fileStorage.deleteFileIfExists(ingredient.customSvgPath)
        IngredientDeleteResult.Deleted
    }

    suspend fun savePhotoFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        fileStorage.saveRecipePhoto(uri)
    }

    suspend fun saveSvgFromUri(uri: Uri): String = withContext(Dispatchers.IO) {
        fileStorage.saveIngredientSvg(uri)
    }

    fun createTempCameraUri(): Pair<Uri, String> {
        val (uri, file) = fileStorage.createTempCameraUri()
        return uri to file.absolutePath
    }

    fun deleteLocalFile(path: String?) {
        fileStorage.deleteFileIfExists(path)
    }

    suspend fun exportSingleRecipeJson(recipeId: Long): String? = withContext(Dispatchers.IO) {
        val recipe = recipeDao.getByIdWithIngredients(recipeId) ?: return@withContext null
        RecipeJsonSerializer.exportRecipe(recipe)
    }

    suspend fun exportFullBackupJson(): String = withContext(Dispatchers.IO) {
        val ingredients = ingredientDao.getAllOnce()
        val recipes = recipeDao.getAllWithIngredientsOnce()
        RecipeJsonSerializer.exportFullBackup(ingredients = ingredients, recipes = recipes)
    }

    suspend fun importFromJson(rawJson: String): ImportResult = withContext(Dispatchers.IO) {
        val payload = RecipeJsonSerializer.parseImportPayload(rawJson)
        database.withTransaction {
            var createdIngredients = 0
            val importedRecipeIds = mutableListOf<Long>()

            when (payload) {
                is ParsedJsonPayload.SingleRecipe -> {
                    val (id, created) = insertTransferRecipe(payload.recipe)
                    importedRecipeIds.add(id)
                    createdIngredients += created
                }

                is ParsedJsonPayload.RecipeList -> {
                    payload.recipes.forEach { dto ->
                        val (id, created) = insertTransferRecipe(dto)
                        importedRecipeIds.add(id)
                        createdIngredients += created
                    }
                }

                is ParsedJsonPayload.FullBackup -> {
                    payload.backup.ingredients.forEach { ingDto ->
                        val normalized = IngredientNameNormalizer.normalize(ingDto.name)
                        val existing = ingredientDao.getByNormalizedName(normalized)
                        if (existing == null) {
                            ingredientDao.insert(
                                IngredientEntity(
                                    name = normalized,
                                    displayName = IngredientNameNormalizer.formatDisplayName(ingDto.displayName),
                                    category = IngredientCategory.fromString(ingDto.category),
                                    kcalPer100 = ingDto.kcalPer100,
                                    proteinPer100 = ingDto.proteinPer100,
                                    carbsPer100 = ingDto.carbsPer100,
                                    fatPer100 = ingDto.fatPer100,
                                    isPantryBasic = ingDto.isPantryBasic,
                                ),
                            )
                            createdIngredients++
                        } else {
                            ingredientDao.update(
                                existing.copy(
                                    displayName = IngredientNameNormalizer.formatDisplayName(ingDto.displayName),
                                    category = IngredientCategory.fromString(ingDto.category),
                                    kcalPer100 = ingDto.kcalPer100,
                                    proteinPer100 = ingDto.proteinPer100,
                                    carbsPer100 = ingDto.carbsPer100,
                                    fatPer100 = ingDto.fatPer100,
                                    isPantryBasic = ingDto.isPantryBasic,
                                ),
                            )
                        }
                    }
                    payload.backup.recipes.forEach { dto ->
                        val (id, created) = insertTransferRecipe(dto)
                        importedRecipeIds.add(id)
                        createdIngredients += created
                    }
                }
            }

            ImportResult(
                importedRecipeIds = importedRecipeIds,
                importedRecipesCount = importedRecipeIds.size,
                createdIngredientsCount = createdIngredients,
            )
        }
    }

    private suspend fun insertTransferRecipe(dto: RecipeTransferDto): Pair<Long, Int> {
        var createdIngredients = 0
        val now = System.currentTimeMillis()
        val recipeIngredients = mutableListOf<RecipeIngredientEntity>()

        dto.ingredients.forEach { ingDto ->
            val normalized = IngredientNameNormalizer.normalize(ingDto.name)
            val existing = ingredientDao.getByNormalizedName(normalized)
            val ingredientId = if (existing != null) {
                existing.id
            } else {
                createdIngredients++
                ingredientDao.insert(
                    IngredientEntity(
                        name = normalized,
                        displayName = IngredientNameNormalizer.formatDisplayName(ingDto.name),
                        category = IngredientCategory.fromString(ingDto.category),
                        kcalPer100 = ingDto.nutritionPer100.kcal.coerceAtLeast(0.0),
                        proteinPer100 = ingDto.nutritionPer100.protein.coerceAtLeast(0.0),
                        carbsPer100 = ingDto.nutritionPer100.carbs.coerceAtLeast(0.0),
                        fatPer100 = ingDto.nutritionPer100.fat.coerceAtLeast(0.0),
                        isPantryBasic = false,
                    ),
                )
            }
            recipeIngredients.add(
                RecipeIngredientEntity(
                    recipeId = 0,
                    ingredientId = ingredientId,
                    amount = if (ingDto.isToTaste) 0.0 else ingDto.amount.coerceAtLeast(0.0),
                    unit = MeasurementUnit.fromString(ingDto.unit),
                    isToTaste = ingDto.isToTaste,
                ),
            )
        }

        val recipeId = recipeDao.saveRecipeWithIngredients(
            recipe = RecipeEntity(
                title = dto.title,
                description = dto.description,
                baseServings = dto.baseServings.coerceAtLeast(1),
                prepTimeMin = dto.prepTimeMin.coerceAtLeast(0),
                cookTimeMin = dto.cookTimeMin.coerceAtLeast(0),
                steps = dto.steps,
                tags = dto.tags,
                photoPath = null,
                createdAt = now,
                updatedAt = now,
            ),
            ingredients = recipeIngredients,
        )

        return recipeId to createdIngredients
    }
}
