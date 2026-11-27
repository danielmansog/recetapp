package com.recetapp.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity

data class RecipeIngredientWithIngredient(
    @Embedded val recipeIngredient: RecipeIngredientEntity,
    @Relation(
        parentColumn = "ingredientId",
        entityColumn = "id",
    )
    val ingredient: IngredientEntity,
)

data class RecipeWithIngredients(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        entity = RecipeIngredientEntity::class,
        parentColumn = "id",
        entityColumn = "recipeId",
    )
    val ingredients: List<RecipeIngredientWithIngredient>,
)
