package com.recetapp.domain

import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.local.relation.RecipeIngredientWithIngredient
import com.recetapp.data.local.relation.RecipeWithIngredients
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NutritionCalculatorTest {
    private val chicken = IngredientEntity(
        id = 1L,
        name = "pechuga de pollo",
        displayName = "Pechuga de pollo",
        category = IngredientCategory.MEAT,
        kcalPer100 = 165.0,
        proteinPer100 = 31.0,
        carbsPer100 = 0.0,
        fatPer100 = 3.6,
    )

    private val rice = IngredientEntity(
        id = 2L,
        name = "arroz",
        displayName = "Arroz",
        category = IngredientCategory.GRAIN,
        kcalPer100 = 350.0,
        proteinPer100 = 7.0,
        carbsPer100 = 78.0,
        fatPer100 = 0.8,
    )

    private val salt = IngredientEntity(
        id = 3L,
        name = "sal",
        displayName = "Sal",
        category = IngredientCategory.SPICE,
        kcalPer100 = 100.0, // Even if non-zero, isToTaste must ignore it
        proteinPer100 = 10.0,
        carbsPer100 = 10.0,
        fatPer100 = 10.0,
    )

    private val sampleRecipe = RecipeWithIngredients(
        recipe = RecipeEntity(
            id = 10L,
            title = "Pollo con arroz",
            description = "",
            baseServings = 2,
            prepTimeMin = 10,
            cookTimeMin = 20,
            steps = listOf("Cocinar"),
            tags = emptyList(),
            createdAt = 1L,
            updatedAt = 1L,
        ),
        ingredients = listOf(
            RecipeIngredientWithIngredient(
                recipeIngredient = RecipeIngredientEntity(1L, 10L, 1L, 300.0, MeasurementUnit.G, false),
                ingredient = chicken,
            ),
            RecipeIngredientWithIngredient(
                recipeIngredient = RecipeIngredientEntity(2L, 10L, 2L, 100.0, MeasurementUnit.G, false),
                ingredient = rice,
            ),
            RecipeIngredientWithIngredient(
                recipeIngredient = RecipeIngredientEntity(3L, 10L, 3L, 0.0, MeasurementUnit.G, true),
                ingredient = salt,
            ),
        ),
    )

    @Test
    fun calculatesBaseServingsAndPerServingCorrectly() {
        val result = NutritionCalculator.calculate(sampleRecipe, selectedServings = 2)
        assertEquals(1.0, result.factor, 1e-6)

        // Chicken 300g = 495 kcal, 93 P, 0 C, 10.8 F
        // Rice 100g = 350 kcal, 7 P, 78 C, 0.8 F
        // Total = 845 kcal, 100 P, 78 C, 11.6 F
        assertEquals(845.0, result.total.kcal, 1e-6)
        assertEquals(100.0, result.total.protein, 1e-6)
        assertEquals(78.0, result.total.carbs, 1e-6)
        assertEquals(11.6, result.total.fat, 1e-6)

        assertEquals(422.5, result.perServing.kcal, 1e-6)
        assertEquals(50.0, result.perServing.protein, 1e-6)
        assertEquals(39.0, result.perServing.carbs, 1e-6)
        assertEquals(5.8, result.perServing.fat, 1e-6)

        val saltScaled = result.scaledIngredients[2]
        assertNull(saltScaled.scaledAmount)
        assertEquals(0.0, saltScaled.nutrition.kcal, 1e-6)
    }

    @Test
    fun scalesProportionallyAndKeepsPerServingConstant() {
        val result = NutritionCalculator.calculate(sampleRecipe, selectedServings = 4)
        assertEquals(2.0, result.factor, 1e-6)
        assertEquals(600.0, result.scaledIngredients[0].scaledAmount!!, 1e-6)
        assertEquals(200.0, result.scaledIngredients[1].scaledAmount!!, 1e-6)

        assertEquals(1690.0, result.total.kcal, 1e-6)
        assertEquals(422.5, result.perServing.kcal, 1e-6)
    }

    @Test
    fun clampsServingsBelowOneToOne() {
        val result = NutritionCalculator.calculate(sampleRecipe, selectedServings = 0)
        assertEquals(1, result.selectedServings)
        assertEquals(0.5, result.factor, 1e-6)
        assertEquals(422.5, result.total.kcal, 1e-6)
    }
}
