package com.recetapp.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val description: String,
    val baseServings: Int,
    val prepTimeMin: Int,
    val cookTimeMin: Int,
    val steps: List<String>,
    val tags: List<String>,
    val photoPath: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
