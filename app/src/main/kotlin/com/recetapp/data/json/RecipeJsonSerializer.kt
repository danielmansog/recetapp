package com.recetapp.data.json

import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import com.recetapp.domain.IngredientNameNormalizer
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement

sealed interface ParsedJsonPayload {
    data class SingleRecipe(val recipe: RecipeTransferDto) : ParsedJsonPayload
    data class RecipeList(val recipes: List<RecipeTransferDto>) : ParsedJsonPayload
    data class FullBackup(val backup: FullBackupDto) : ParsedJsonPayload
}

object RecipeJsonSerializer {
    private const val SUPPORTED_SCHEMA_VERSION = 1

    val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
        isLenient = true
    }

    val AI_PROMPT_TEMPLATE: String = """
        Genera una receta en español y devuélvela ÚNICAMENTE como un JSON válido (sin texto adicional) siguiendo exactamente este esquema (schema_version = 1):

        {
          "schema_version": 1,
          "title": "Nombre de la receta",
          "description": "Descripción breve del plato.",
          "base_servings": 2,
          "prep_time_min": 10,
          "cook_time_min": 20,
          "tags": ["comida", "alto en proteína"],
          "steps": [
            "Paso 1 detallado.",
            "Paso 2 detallado."
          ],
          "ingredients": [
            {
              "name": "Pechuga de pollo",
              "amount": 300,
              "unit": "g",
              "is_to_taste": false,
              "category": "MEAT",
              "nutrition_per_100": {
                "kcal": 165,
                "protein": 31,
                "carbs": 0,
                "fat": 3.6
              }
            },
            {
              "name": "Sal",
              "amount": 0,
              "unit": "g",
              "is_to_taste": true,
              "category": "SPICE",
              "nutrition_per_100": {
                "kcal": 0,
                "protein": 0,
                "carbs": 0,
                "fat": 0
              }
            }
          ]
        }

        Reglas obligatorias:
        - "unit" solo puede ser "g" o "ml".
        - "category" debe ser uno de: MEAT, FISH, VEGETABLE, FRUIT, DAIRY, GRAIN, LEGUME, SPICE, OIL_SAUCE, OTHER.
        - "nutrition_per_100" corresponde siempre a 100 g o 100 ml del ingrediente.
        - Si un ingrediente es "al gusto" (pizca, sal, pimienta), pon "amount": 0 y "is_to_taste": true.
    """.trimIndent()

    fun toRecipeDto(recipeWithIngredients: RecipeWithIngredients): RecipeTransferDto {
        val recipe = recipeWithIngredients.recipe
        return RecipeTransferDto(
            schemaVersion = SUPPORTED_SCHEMA_VERSION,
            title = recipe.title,
            description = recipe.description,
            baseServings = recipe.baseServings.coerceAtLeast(1),
            prepTimeMin = recipe.prepTimeMin.coerceAtLeast(0),
            cookTimeMin = recipe.cookTimeMin.coerceAtLeast(0),
            tags = recipe.tags,
            steps = recipe.steps,
            ingredients = recipeWithIngredients.ingredients.map { item ->
                val ing = item.ingredient
                val ri = item.recipeIngredient
                RecipeIngredientTransferDto(
                    name = ing.displayName,
                    amount = if (ri.isToTaste) 0.0 else ri.amount.coerceAtLeast(0.0),
                    unit = ri.unit.label,
                    isToTaste = ri.isToTaste,
                    category = ing.category.name,
                    nutritionPer100 = NutritionTransferDto(
                        kcal = ing.kcalPer100,
                        protein = ing.proteinPer100,
                        carbs = ing.carbsPer100,
                        fat = ing.fatPer100,
                    ),
                )
            },
        )
    }

    fun exportRecipe(recipeWithIngredients: RecipeWithIngredients): String {
        return json.encodeToString(toRecipeDto(recipeWithIngredients))
    }

    fun exportFullBackup(
        ingredients: List<IngredientEntity>,
        recipes: List<RecipeWithIngredients>,
        exportedAt: Long = System.currentTimeMillis(),
    ): String {
        val backup = FullBackupDto(
            schemaVersion = SUPPORTED_SCHEMA_VERSION,
            exportedAt = exportedAt,
            ingredients = ingredients.map { ing ->
                IngredientBackupDto(
                    name = ing.name,
                    displayName = ing.displayName,
                    category = ing.category.name,
                    kcalPer100 = ing.kcalPer100,
                    proteinPer100 = ing.proteinPer100,
                    carbsPer100 = ing.carbsPer100,
                    fatPer100 = ing.fatPer100,
                    isPantryBasic = ing.isPantryBasic,
                )
            },
            recipes = recipes.map { toRecipeDto(it) },
        )
        return json.encodeToString(backup)
    }

    fun parseImportPayload(rawInput: String): ParsedJsonPayload {
        val cleaned = stripCodeFences(rawInput)
        if (cleaned.isBlank()) {
            throw IllegalArgumentException("El JSON está vacío.")
        }

        val element = runCatching { json.parseToJsonElement(cleaned) }
            .getOrElse { throw IllegalArgumentException("Formato JSON inválido: ${it.message ?: "error de sintaxis"}") }

        return when (element) {
            is JsonArray -> {
                val list = element.map { item ->
                    sanitizeAndValidateRecipe(json.decodeFromJsonElement<RecipeTransferDto>(item))
                }
                if (list.isEmpty()) {
                    throw IllegalArgumentException("La lista de recetas está vacía.")
                }
                ParsedJsonPayload.RecipeList(list)
            }

            is JsonObject -> {
                if ("recipes" in element && "ingredients" in element) {
                    val backup = json.decodeFromJsonElement<FullBackupDto>(element)
                    if (backup.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
                        throw IllegalArgumentException("Versión de esquema no soportada: ${backup.schemaVersion}")
                    }
                    val sanitizedBackup = backup.copy(
                        ingredients = backup.ingredients.map { sanitizeBackupIngredient(it) },
                        recipes = backup.recipes.map { sanitizeAndValidateRecipe(it) },
                    )
                    ParsedJsonPayload.FullBackup(sanitizedBackup)
                } else {
                    val recipe = sanitizeAndValidateRecipe(json.decodeFromJsonElement<RecipeTransferDto>(element))
                    ParsedJsonPayload.SingleRecipe(recipe)
                }
            }

            else -> throw IllegalArgumentException("El JSON debe representar una receta o una copia de seguridad.")
        }
    }

    fun stripCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val lines = trimmed.lines()
        val droppedFirst = if (lines.firstOrNull()?.startsWith("```") == true) lines.drop(1) else lines
        val droppedLast = if (droppedFirst.lastOrNull()?.trim() == "```") droppedFirst.dropLast(1) else droppedFirst
        return droppedLast.joinToString("\n").trim()
    }

    private fun sanitizeBackupIngredient(dto: IngredientBackupDto): IngredientBackupDto {
        val normalizedName = IngredientNameNormalizer.normalize(dto.name.ifBlank { dto.displayName })
        if (normalizedName.isBlank()) {
            throw IllegalArgumentException("Hay un ingrediente sin nombre en el backup.")
        }
        return dto.copy(
            name = normalizedName,
            displayName = IngredientNameNormalizer.formatDisplayName(dto.displayName.ifBlank { dto.name }),
            category = IngredientCategory.fromString(dto.category).name,
            kcalPer100 = dto.kcalPer100.coerceAtLeast(0.0),
            proteinPer100 = dto.proteinPer100.coerceAtLeast(0.0),
            carbsPer100 = dto.carbsPer100.coerceAtLeast(0.0),
            fatPer100 = dto.fatPer100.coerceAtLeast(0.0),
        )
    }

    private fun sanitizeAndValidateRecipe(dto: RecipeTransferDto): RecipeTransferDto {
        if (dto.schemaVersion != SUPPORTED_SCHEMA_VERSION) {
            throw IllegalArgumentException("Versión de esquema no soportada: ${dto.schemaVersion}")
        }
        val title = dto.title.trim()
        if (title.isBlank()) {
            throw IllegalArgumentException("La receta debe tener un título válido.")
        }
        val sanitizedIngredients = dto.ingredients.map { ing ->
            val ingName = ing.name.trim()
            if (ingName.isBlank()) {
                throw IllegalArgumentException("Todos los ingredientes de \"$title\" deben tener nombre.")
            }
            val unit = MeasurementUnit.fromString(ing.unit).label
            val category = IngredientCategory.fromString(ing.category).name
            val amount = if (ing.isToTaste) 0.0 else ing.amount.coerceAtLeast(0.0)
            ing.copy(
                name = ingName,
                amount = amount,
                unit = unit,
                category = category,
                nutritionPer100 = NutritionTransferDto(
                    kcal = ing.nutritionPer100.kcal.coerceAtLeast(0.0),
                    protein = ing.nutritionPer100.protein.coerceAtLeast(0.0),
                    carbs = ing.nutritionPer100.carbs.coerceAtLeast(0.0),
                    fat = ing.nutritionPer100.fat.coerceAtLeast(0.0),
                ),
            )
        }
        return dto.copy(
            title = title,
            description = dto.description.trim(),
            baseServings = dto.baseServings.coerceAtLeast(1),
            prepTimeMin = dto.prepTimeMin.coerceAtLeast(0),
            cookTimeMin = dto.cookTimeMin.coerceAtLeast(0),
            tags = dto.tags.map { it.trim() }.filter { it.isNotEmpty() }.distinct(),
            steps = dto.steps.map { it.trim() }.filter { it.isNotEmpty() },
            ingredients = sanitizedIngredients,
        )
    }
}
