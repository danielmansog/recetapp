package com.recetapp.domain

import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.local.relation.RecipeWithIngredients

data class NutritionSummary(
    val kcal: Double,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
) {
    operator fun plus(other: NutritionSummary): NutritionSummary = NutritionSummary(
        kcal = kcal + other.kcal,
        protein = protein + other.protein,
        carbs = carbs + other.carbs,
        fat = fat + other.fat,
    )

    operator fun div(divisor: Double): NutritionSummary {
        if (divisor <= 0.0) return ZERO
        return NutritionSummary(
            kcal = kcal / divisor,
            protein = protein / divisor,
            carbs = carbs / divisor,
            fat = fat / divisor,
        )
    }

    companion object {
        val ZERO = NutritionSummary(kcal = 0.0, protein = 0.0, carbs = 0.0, fat = 0.0)
    }
}

data class ScaledIngredient(
    val recipeIngredient: RecipeIngredientEntity,
    val ingredient: IngredientEntity,
    val scaledAmount: Double?,
    val nutrition: NutritionSummary,
)

data class ScaledRecipeNutrition(
    val selectedServings: Int,
    val factor: Double,
    val scaledIngredients: List<ScaledIngredient>,
    val total: NutritionSummary,
    val perServing: NutritionSummary,
)

object NutritionCalculator {
    fun calculate(
        recipeWithIngredients: RecipeWithIngredients,
        selectedServings: Int = recipeWithIngredients.recipe.baseServings,
    ): ScaledRecipeNutrition {
        val safeServings = selectedServings.coerceAtLeast(1)
        val safeBaseServings = recipeWithIngredients.recipe.baseServings.coerceAtLeast(1)
        val factor = safeServings.toDouble() / safeBaseServings.toDouble()

        val scaledIngredients = recipeWithIngredients.ingredients.map { item ->
            val ri = item.recipeIngredient
            val ing = item.ingredient
            if (ri.isToTaste) {
                ScaledIngredient(
                    recipeIngredient = ri,
                    ingredient = ing,
                    scaledAmount = null,
                    nutrition = NutritionSummary.ZERO,
                )
            } else {
                val scaledAmount = ri.amount.coerceAtLeast(0.0) * factor
                val ratio = scaledAmount / 100.0
                val nutrition = NutritionSummary(
                    kcal = ratio * ing.kcalPer100.coerceAtLeast(0.0),
                    protein = ratio * ing.proteinPer100.coerceAtLeast(0.0),
                    carbs = ratio * ing.carbsPer100.coerceAtLeast(0.0),
                    fat = ratio * ing.fatPer100.coerceAtLeast(0.0),
                )
                ScaledIngredient(
                    recipeIngredient = ri,
                    ingredient = ing,
                    scaledAmount = scaledAmount,
                    nutrition = nutrition,
                )
            }
        }

        val total = scaledIngredients.fold(NutritionSummary.ZERO) { acc, item -> acc + item.nutrition }
        val perServing = total / safeServings.toDouble()

        return ScaledRecipeNutrition(
            selectedServings = safeServings,
            factor = factor,
            scaledIngredients = scaledIngredients,
            total = total,
            perServing = perServing,
        )
    }
}
