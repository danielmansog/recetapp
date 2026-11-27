package com.recetapp.domain

import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.relation.RecipeWithIngredients

enum class MatchMode {
    EXACT_100,
    PARTIAL,
}

data class RecipeMatchResult(
    val recipeWithIngredients: RecipeWithIngredients,
    val matchedCount: Int,
    val requiredCount: Int,
    val matchPercentage: Double,
    val missingIngredients: List<IngredientEntity>,
) {
    val isFullMatch: Boolean get() = missingIngredients.isEmpty()
}

object IngredientMatcher {
    fun matchRecipes(
        recipes: List<RecipeWithIngredients>,
        selectedIngredientIds: Set<Long>,
        pantryBasicIds: Set<Long>,
        includePantryBasics: Boolean,
        mode: MatchMode,
        ignoreToTaste: Boolean = true,
    ): List<RecipeMatchResult> {
        val availableIds = if (includePantryBasics) {
            selectedIngredientIds + pantryBasicIds
        } else {
            selectedIngredientIds
        }

        val results = recipes.map { recipeWithIngredients ->
            val requiredItems = recipeWithIngredients.ingredients
                .filter { item -> !(ignoreToTaste && item.recipeIngredient.isToTaste) }
                .distinctBy { it.ingredient.id }

            val requiredCount = requiredItems.size
            val missing = requiredItems
                .filter { item -> item.ingredient.id !in availableIds }
                .map { it.ingredient }
            val matchedCount = (requiredCount - missing.size).coerceAtLeast(0)
            val percentage = if (requiredCount == 0) {
                100.0
            } else {
                (matchedCount.toDouble() / requiredCount.toDouble()) * 100.0
            }

            RecipeMatchResult(
                recipeWithIngredients = recipeWithIngredients,
                matchedCount = matchedCount,
                requiredCount = requiredCount,
                matchPercentage = percentage,
                missingIngredients = missing,
            )
        }

        return when (mode) {
            MatchMode.EXACT_100 -> results
                .filter { it.missingIngredients.isEmpty() && (it.requiredCount == 0 || availableIds.isNotEmpty()) }
                .sortedBy { it.recipeWithIngredients.recipe.title.lowercase() }

            MatchMode.PARTIAL -> results
                .filter { it.matchedCount > 0 || it.requiredCount == 0 }
                .sortedWith(
                    compareByDescending<RecipeMatchResult> { it.matchPercentage }
                        .thenBy { it.missingIngredients.size }
                        .thenBy { it.recipeWithIngredients.recipe.title.lowercase() },
                )
        }
    }

    fun formatMissingSummary(missing: List<IngredientEntity>): String {
        if (missing.isEmpty()) return ""
        val names = missing.joinToString(", ") { it.displayName }
        return if (missing.size == 1) {
            "Te falta 1: $names"
        } else {
            "Te faltan ${missing.size}: $names"
        }
    }
}
