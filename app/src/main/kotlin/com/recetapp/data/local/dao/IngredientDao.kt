package com.recetapp.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.recetapp.data.local.entity.IngredientEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface IngredientDao {
    @Query("SELECT * FROM ingredients ORDER BY displayName COLLATE NOCASE ASC")
    fun observeAll(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients WHERE isPantryBasic = 1 ORDER BY displayName COLLATE NOCASE ASC")
    fun observePantryBasics(): Flow<List<IngredientEntity>>

    @Query("SELECT * FROM ingredients ORDER BY displayName COLLATE NOCASE ASC")
    suspend fun getAllOnce(): List<IngredientEntity>

    @Query("SELECT * FROM ingredients WHERE id = :id")
    suspend fun getById(id: Long): IngredientEntity?

    @Query("SELECT * FROM ingredients WHERE name = :normalizedName LIMIT 1")
    suspend fun getByNormalizedName(normalizedName: String): IngredientEntity?

    @Query("SELECT COUNT(*) FROM ingredients")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(DISTINCT recipeId) FROM recipe_ingredients WHERE ingredientId = :ingredientId")
    suspend fun countRecipeUsages(ingredientId: Long): Int

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(ingredient: IngredientEntity): Long

    @Update
    suspend fun update(ingredient: IngredientEntity)

    @Query("UPDATE ingredients SET isPantryBasic = :isPantryBasic WHERE id = :id")
    suspend fun updatePantryBasic(id: Long, isPantryBasic: Boolean)

    @Delete
    suspend fun delete(ingredient: IngredientEntity)
}
