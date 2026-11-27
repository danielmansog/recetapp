package com.recetapp.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.recetapp.data.local.converter.RoomConverters
import com.recetapp.data.local.dao.IngredientDao
import com.recetapp.data.local.dao.RecipeDao
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity

@Database(
    entities = [
        IngredientEntity::class,
        RecipeEntity::class,
        RecipeIngredientEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(RoomConverters::class)
abstract class RecetAppDatabase : RoomDatabase() {
    abstract fun ingredientDao(): IngredientDao
    abstract fun recipeDao(): RecipeDao

    companion object {
        private const val DATABASE_NAME = "recetapp.db"

        fun create(context: Context): RecetAppDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                RecetAppDatabase::class.java,
                DATABASE_NAME,
            ).build()
        }
    }
}
