package com.recetapp.domain

import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.local.relation.RecipeIngredientWithIngredient
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientMatcherTest {
    private fun ing(id: Long, name: String, basic: Boolean = false) = IngredientEntity(
        id = id,
        name = name.lowercase(),
        displayName = name,
        category = IngredientCategory.OTHER,
        kcalPer100 = 100.0,
        proteinPer100 = 1.0,
        carbsPer100 = 1.0,
        fatPer100 = 1.0,
        isPantryBasic = basic,
    )

    private val chicken = ing(1L, "Pollo")
    private val rice = ing(2L, "Arroz")
    private val cream = ing(3L, "Nata")
    private val mushroom = ing(4L, "Champiñones")
    private val salt = ing(5L, "Sal", basic = true)
    private val oil = ing(6L, "Aceite", basic = true)

    private fun recipe(id: Long, title: String, vararg items: Pair<IngredientEntity, Boolean>): RecipeWithIngredients {
        return RecipeWithIngredients(
            recipe = RecipeEntity(
                id = id,
                title = title,
                description = "",
                baseServings = 2,
                prepTimeMin = 5,
                cookTimeMin = 10,
                steps = emptyList(),
                tags = emptyList(),
                createdAt = 1L,
                updatedAt = 1L,
            ),
            ingredients = items.mapIndexed { idx, (ing, isToTaste) ->
                RecipeIngredientWithIngredient(
                    recipeIngredient = RecipeIngredientEntity(
                        id = idx.toLong() + 1,
                        recipeId = id,
                        ingredientId = ing.id,
                        amount = if (isToTaste) 0.0 else 100.0,
                        unit = MeasurementUnit.G,
                        isToTaste = isToTaste,
                    ),
                    ingredient = ing,
                )
            },
        )
    }

    private val r1 = recipe(1L, "Pollo con arroz", chicken to false, rice to false, salt to true, oil to false)
    private val r2 = recipe(2L, "Pollo con nata", chicken to false, cream to false, mushroom to false, salt to true)

    @Test
    fun exactModeIncludesPantryBasicsAndIgnoresToTasteByDefault() {
        val results = IngredientMatcher.matchRecipes(
            recipes = listOf(r1, r2),
            selectedIngredientIds = setOf(chicken.id, rice.id),
            pantryBasicIds = setOf(salt.id, oil.id),
            includePantryBasics = true,
            mode = MatchMode.EXACT_100,
        )
        assertEquals(1, results.size)
        assertEquals("Pollo con arroz", results.first().recipeWithIngredients.recipe.title)
        assertEquals(100.0, results.first().matchPercentage, 1e-6)
    }

    @Test
    fun disablingPantryBasicsExcludesRecipeRequiringOil() {
        val results = IngredientMatcher.matchRecipes(
            recipes = listOf(r1, r2),
            selectedIngredientIds = setOf(chicken.id, rice.id),
            pantryBasicIds = setOf(salt.id, oil.id),
            includePantryBasics = false,
            mode = MatchMode.EXACT_100,
        )
        assertEquals(0, results.size)
    }

    @Test
    fun partialModeSortsByPercentageAndReportsMissingIngredients() {
        val results = IngredientMatcher.matchRecipes(
            recipes = listOf(r1, r2),
            selectedIngredientIds = setOf(chicken.id, rice.id),
            pantryBasicIds = setOf(salt.id, oil.id),
            includePantryBasics = true,
            mode = MatchMode.PARTIAL,
        )
        assertEquals(2, results.size)
        assertEquals("Pollo con arroz", results[0].recipeWithIngredients.recipe.title)
        assertEquals(100.0, results[0].matchPercentage, 1e-6)

        assertEquals("Pollo con nata", results[1].recipeWithIngredients.recipe.title)
        assertEquals(1, results[1].matchedCount)
        assertEquals(3, results[1].requiredCount)
        assertEquals(listOf(cream, mushroom), results[1].missingIngredients)
        assertEquals(
            "Te faltan 2: Nata, Champiñones",
            IngredientMatcher.formatMissingSummary(results[1].missingIngredients),
        )
    }
}
