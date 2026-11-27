package com.recetapp.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.recetapp.data.model.IngredientCategory

@Entity(
    tableName = "ingredients",
    indices = [Index(value = ["name"], unique = true)],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val displayName: String,
    val category: IngredientCategory,
    val customSvgPath: String? = null,
    val kcalPer100: Double,
    val proteinPer100: Double,
    val carbsPer100: Double,
    val fatPer100: Double,
    val isPantryBasic: Boolean = false,
)
