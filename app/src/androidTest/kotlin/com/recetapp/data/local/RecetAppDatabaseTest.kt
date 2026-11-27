package com.recetapp.data.local

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RecetAppDatabaseTest {
    private lateinit var db: RecetAppDatabase

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, RecetAppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun uniqueNormalizedNameRejectsDuplicateIngredient() = runBlocking {
        val dao = db.ingredientDao()
        dao.insert(
            IngredientEntity(
                name = "sal",
                displayName = "Sal",
                category = IngredientCategory.SPICE,
                kcalPer100 = 0.0,
                proteinPer100 = 0.0,
                carbsPer100 = 0.0,
                fatPer100 = 0.0,
            ),
        )
        try {
            dao.insert(
                IngredientEntity(
                    name = "sal",
                    displayName = "Sal fina",
                    category = IngredientCategory.SPICE,
                    kcalPer100 = 0.0,
                    proteinPer100 = 0.0,
                    carbsPer100 = 0.0,
                    fatPer100 = 0.0,
                ),
            )
            fail("Expected SQLiteConstraintException for duplicate ingredient name")
        } catch (_: SQLiteConstraintException) {
            // Expected
        }
    }

    @Test
    fun deletingRecipeCascadesRecipeIngredientsAndRestrictBlocksUsedIngredient() = runBlocking {
        val ingDao = db.ingredientDao()
        val recipeDao = db.recipeDao()

        val ingId = ingDao.insert(
            IngredientEntity(
                name = "arroz",
                displayName = "Arroz",
                category = IngredientCategory.GRAIN,
                kcalPer100 = 350.0,
                proteinPer100 = 7.0,
                carbsPer100 = 78.0,
                fatPer100 = 0.8,
            ),
        )

        val recipeId = recipeDao.saveRecipeWithIngredients(
            recipe = RecipeEntity(
                title = "Arroz blanco",
                description = "Simple",
                baseServings = 2,
                prepTimeMin = 2,
                cookTimeMin = 15,
                steps = listOf("Cocer el arroz."),
                tags = listOf("básico"),
                createdAt = 1L,
                updatedAt = 1L,
            ),
            ingredients = listOf(
                RecipeIngredientEntity(
                    recipeId = 0L,
                    ingredientId = ingId,
                    amount = 200.0,
                    unit = MeasurementUnit.G,
                    isToTaste = false,
                ),
            ),
        )

        val loaded = recipeDao.getByIdWithIngredients(recipeId)
        assertNotNull(loaded)
        assertEquals(1, loaded!!.ingredients.size)
        assertEquals(1, ingDao.countRecipeUsages(ingId))

        // Deleting ingredient while in use must fail via ON DELETE RESTRICT
        val ing = ingDao.getById(ingId)!!
        try {
            ingDao.delete(ing)
            fail("Expected SQLiteConstraintException for ON DELETE RESTRICT")
        } catch (_: SQLiteConstraintException) {
            // Expected
        }

        // Deleting recipe cascades recipe_ingredients, allowing ingredient delete afterwards
        recipeDao.deleteRecipeById(recipeId)
        assertNull(recipeDao.getByIdWithIngredients(recipeId))
        assertEquals(0, ingDao.countRecipeUsages(ingId))
        ingDao.delete(ing)
        assertNull(ingDao.getById(ingId))
    }

    @Test
    fun seederIsIdempotentAndPopulatesInitialCatalog() = runBlocking {
        val seeder = DatabaseSeeder(db)
        seeder.seedIfEmpty()
        val firstCount = db.recipeDao().countAll()
        val firstIngCount = db.ingredientDao().countAll()
        seeder.seedIfEmpty()
        assertEquals(firstCount, db.recipeDao().countAll())
        assertEquals(firstIngCount, db.ingredientDao().countAll())
        assertEquals(3, firstCount)
    }
}
