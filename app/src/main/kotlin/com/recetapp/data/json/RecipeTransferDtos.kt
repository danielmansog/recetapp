package com.recetapp.data.json

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NutritionTransferDto(
    val kcal: Double = 0.0,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
)

@Serializable
data class RecipeIngredientTransferDto(
    val name: String,
    val amount: Double = 0.0,
    val unit: String = "g",
    @SerialName("is_to_taste")
    val isToTaste: Boolean = false,
    val category: String = "OTHER",
    @SerialName("nutrition_per_100")
    val nutritionPer100: NutritionTransferDto = NutritionTransferDto(),
)

@Serializable
data class RecipeTransferDto(
    @SerialName("schema_version")
    val schemaVersion: Int = 1,
    val title: String,
    val description: String = "",
    @SerialName("base_servings")
    val baseServings: Int = 1,
    @SerialName("prep_time_min")
    val prepTimeMin: Int = 0,
    @SerialName("cook_time_min")
    val cookTimeMin: Int = 0,
    val tags: List<String> = emptyList(),
    val steps: List<String> = emptyList(),
    val ingredients: List<RecipeIngredientTransferDto> = emptyList(),
)

@Serializable
data class IngredientBackupDto(
    val name: String,
    @SerialName("display_name")
    val displayName: String,
    val category: String = "OTHER",
    @SerialName("kcal_per_100")
    val kcalPer100: Double = 0.0,
    @SerialName("protein_per_100")
    val proteinPer100: Double = 0.0,
    @SerialName("carbs_per_100")
    val carbsPer100: Double = 0.0,
    @SerialName("fat_per_100")
    val fatPer100: Double = 0.0,
    @SerialName("is_pantry_basic")
    val isPantryBasic: Boolean = false,
)

@Serializable
data class FullBackupDto(
    @SerialName("schema_version")
    val schemaVersion: Int = 1,
    @SerialName("exported_at")
    val exportedAt: Long = 0L,
    val ingredients: List<IngredientBackupDto> = emptyList(),
    val recipes: List<RecipeTransferDto> = emptyList(),
)
