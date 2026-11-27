package com.recetapp.data.json

import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.local.relation.RecipeIngredientWithIngredient
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecipeJsonSerializerTest {
    @Test
    fun parsesSpecExampleSingleRecipeWithMarkdownCodeFences() {
        val raw = """
            ```json
            {
              "schema_version": 1,
              "title": "Pollo al curry con arroz",
              "description": "Receta rápida de pollo al curry.",
              "base_servings": 2,
              "prep_time_min": 10,
              "cook_time_min": 20,
              "tags": ["comida", "alto en proteína"],
              "steps": [
                "Cortar el pollo en dados.",
                "Cocinar el arroz en agua hirviendo."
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
                  "amount": 5,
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
            ```
        """.trimIndent()

        val parsed = RecipeJsonSerializer.parseImportPayload(raw)
        assertTrue(parsed is ParsedJsonPayload.SingleRecipe)
        val recipe = (parsed as ParsedJsonPayload.SingleRecipe).recipe
        assertEquals("Pollo al curry con arroz", recipe.title)
        assertEquals(2, recipe.ingredients.size)
        assertEquals(0.0, recipe.ingredients[1].amount, 1e-6) // toTaste resets amount to 0.0
    }

    @Test
    fun roundTripsFullBackup() {
        val ing = IngredientEntity(
            id = 1L,
            name = "aceite de oliva",
            displayName = "Aceite de oliva",
            category = IngredientCategory.OIL_SAUCE,
            kcalPer100 = 884.0,
            proteinPer100 = 0.0,
            carbsPer100 = 0.0,
            fatPer100 = 100.0,
            isPantryBasic = true,
        )
        val recipe = RecipeWithIngredients(
            recipe = RecipeEntity(
                id = 1L,
                title = "Tostada con aceite",
                description = "Clásico desayuno.",
                baseServings = 1,
                prepTimeMin = 2,
                cookTimeMin = 2,
                steps = listOf("Tostar y aliñar."),
                tags = listOf("desayuno"),
                createdAt = 100L,
                updatedAt = 200L,
            ),
            ingredients = listOf(
                RecipeIngredientWithIngredient(
                    recipeIngredient = RecipeIngredientEntity(1L, 1L, 1L, 15.0, MeasurementUnit.ML, false),
                    ingredient = ing,
                ),
            ),
        )

        val jsonText = RecipeJsonSerializer.exportFullBackup(listOf(ing), listOf(recipe), exportedAt = 999L)
        val parsed = RecipeJsonSerializer.parseImportPayload(jsonText)
        assertTrue(parsed is ParsedJsonPayload.FullBackup)
        val backup = (parsed as ParsedJsonPayload.FullBackup).backup
        assertEquals(1, backup.ingredients.size)
        assertTrue(backup.ingredients[0].isPantryBasic)
        assertEquals(1, backup.recipes.size)
        assertEquals("ml", backup.recipes[0].ingredients[0].unit)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchemaVersion() {
        val raw = """{"schema_version": 99, "title": "Futuro"}"""
        RecipeJsonSerializer.parseImportPayload(raw)
    }
}
