package com.recetapp.data.local

import androidx.room.withTransaction
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.local.entity.RecipeEntity
import com.recetapp.data.local.entity.RecipeIngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import com.recetapp.domain.IngredientNameNormalizer

class DatabaseSeeder(
    private val database: RecetAppDatabase,
) {
    suspend fun seedIfEmpty() {
        val ingredientDao = database.ingredientDao()
        val recipeDao = database.recipeDao()
        if (ingredientDao.countAll() > 0 || recipeDao.countAll() > 0) return

        database.withTransaction {
            if (ingredientDao.countAll() > 0 || recipeDao.countAll() > 0) return@withTransaction

            val now = System.currentTimeMillis()
            val ingredientIds = mutableMapOf<String, Long>()

            suspend fun addIngredient(
                displayName: String,
                category: IngredientCategory,
                kcal: Double,
                protein: Double,
                carbs: Double,
                fat: Double,
                isPantryBasic: Boolean = false,
            ): Long {
                val normalized = IngredientNameNormalizer.normalize(displayName)
                val id = ingredientDao.insert(
                    IngredientEntity(
                        name = normalized,
                        displayName = displayName,
                        category = category,
                        kcalPer100 = kcal,
                        proteinPer100 = protein,
                        carbsPer100 = carbs,
                        fatPer100 = fat,
                        isPantryBasic = isPantryBasic,
                    ),
                )
                ingredientIds[normalized] = id
                return id
            }

            // Básicos de despensa
            val waterId = addIngredient("Agua", IngredientCategory.OTHER, 0.0, 0.0, 0.0, 0.0, isPantryBasic = true)
            val saltId = addIngredient("Sal", IngredientCategory.SPICE, 0.0, 0.0, 0.0, 0.0, isPantryBasic = true)
            val pepperId = addIngredient("Pimienta negra", IngredientCategory.SPICE, 251.0, 10.4, 64.0, 3.3, isPantryBasic = true)
            val oliveOilId = addIngredient("Aceite de oliva virgen extra", IngredientCategory.OIL_SAUCE, 884.0, 0.0, 0.0, 100.0, isPantryBasic = true)
            val garlicId = addIngredient("Ajo", IngredientCategory.VEGETABLE, 149.0, 6.4, 33.1, 0.5, isPantryBasic = true)

            // Carnes y pescados
            val chickenId = addIngredient("Pechuga de pollo", IngredientCategory.MEAT, 165.0, 31.0, 0.0, 3.6)
            val salmonId = addIngredient("Lomo de salmón", IngredientCategory.FISH, 208.0, 20.4, 0.0, 13.4)

            // Verduras y frutas
            val onionId = addIngredient("Cebolla", IngredientCategory.VEGETABLE, 40.0, 1.1, 9.3, 0.1)
            val spinachId = addIngredient("Espinacas frescas", IngredientCategory.VEGETABLE, 23.0, 2.9, 3.6, 0.4)
            val tomatoId = addIngredient("Tomate maduro", IngredientCategory.VEGETABLE, 18.0, 0.9, 3.9, 0.2)
            val mushroomId = addIngredient("Champiñones", IngredientCategory.VEGETABLE, 22.0, 3.1, 3.3, 0.3)
            val lemonId = addIngredient("Zumo de limón", IngredientCategory.FRUIT, 22.0, 0.4, 6.9, 0.2)
            val bananaId = addIngredient("Plátano", IngredientCategory.FRUIT, 89.0, 1.1, 22.8, 0.3)
            val blueberriesId = addIngredient("Arándanos", IngredientCategory.FRUIT, 57.0, 0.7, 14.5, 0.3)

            // Lácteos, cereales, legumbres y especias
            val yogurtId = addIngredient("Yogur griego natural", IngredientCategory.DAIRY, 97.0, 9.0, 3.6, 5.0)
            val coconutMilkId = addIngredient("Leche de coco", IngredientCategory.OIL_SAUCE, 230.0, 2.3, 5.5, 23.8)
            val creamId = addIngredient("Nata para cocinar", IngredientCategory.DAIRY, 206.0, 2.4, 3.4, 20.0)
            val riceId = addIngredient("Arroz basmati", IngredientCategory.GRAIN, 354.0, 8.2, 77.8, 0.9)
            val oatsId = addIngredient("Copos de avena", IngredientCategory.GRAIN, 389.0, 16.9, 66.3, 6.9)
            val chickpeasId = addIngredient("Garbanzos cocidos", IngredientCategory.LEGUME, 164.0, 8.9, 27.4, 2.6)
            val curryId = addIngredient("Curry en polvo", IngredientCategory.SPICE, 325.0, 14.3, 55.8, 14.0)
            val cinnamonId = addIngredient("Canela molida", IngredientCategory.SPICE, 247.0, 4.0, 80.6, 1.2)

            // Receta 1: Pollo al curry con arroz
            recipeDao.saveRecipeWithIngredients(
                recipe = RecipeEntity(
                    title = "Pollo al curry con arroz basmati",
                    description = "Pechuga de pollo jugosa en salsa aromática de curry y leche de coco acompañada de arroz basmati suelto.",
                    baseServings = 2,
                    prepTimeMin = 10,
                    cookTimeMin = 20,
                    tags = listOf("comida", "alto en proteína", "sin gluten"),
                    steps = listOf(
                        "Lavar el arroz basmati hasta que el agua salga clara y cocerlo en abundante agua con una pizca de sal durante 12 minutos.",
                        "Picar la cebolla y el ajo muy finos; cortar la pechuga de pollo en dados uniformes.",
                        "Pochar la cebolla y el ajo en aceite de oliva a fuego medio hasta que estén tiernos y añadir el curry en polvo.",
                        "Incorporar el pollo, dorar ligeramente y verter la leche de coco. Cocinar a fuego suave 10 minutos hasta espesar.",
                        "Salpimentar al gusto y servir sobre el arroz recién hecho.",
                    ),
                    createdAt = now - 300_000L,
                    updatedAt = now - 300_000L,
                ),
                ingredients = listOf(
                    RecipeIngredientEntity(recipeId = 0, ingredientId = chickenId, amount = 320.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = riceId, amount = 140.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = onionId, amount = 90.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = garlicId, amount = 6.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = coconutMilkId, amount = 180.0, unit = MeasurementUnit.ML),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = oliveOilId, amount = 15.0, unit = MeasurementUnit.ML),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = curryId, amount = 8.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = waterId, amount = 320.0, unit = MeasurementUnit.ML),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = saltId, amount = 0.0, unit = MeasurementUnit.G, isToTaste = true),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = pepperId, amount = 0.0, unit = MeasurementUnit.G, isToTaste = true),
                ),
            )

            // Receta 2: Salmón al horno con espinacas y limón
            recipeDao.saveRecipeWithIngredients(
                recipe = RecipeEntity(
                    title = "Salmón al horno con espinacas y limón",
                    description = "Lomos de salmón asados al punto sobre cama de espinacas salteadas con ajo, champiñones y toque cítrico.",
                    baseServings = 2,
                    prepTimeMin = 10,
                    cookTimeMin = 15,
                    tags = listOf("cena", "rápida", "omega 3"),
                    steps = listOf(
                        "Precalentar el horno a 200 °C y disponer los lomos de salmón en una fuente con un chorrito de aceite y zumo de limón.",
                        "Hornear durante 12-14 minutos hasta que el centro quede jugoso.",
                        "Mientras tanto, laminar los champiñones y saltearlos con ajo picado y aceite de oliva.",
                        "Añadir las espinacas frescas y remover 2 minutos hasta que reduzcan.",
                        "Servir el salmón sobre el salteado con sal y pimienta al gusto.",
                    ),
                    createdAt = now - 200_000L,
                    updatedAt = now - 200_000L,
                ),
                ingredients = listOf(
                    RecipeIngredientEntity(recipeId = 0, ingredientId = salmonId, amount = 300.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = spinachId, amount = 160.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = mushroomId, amount = 120.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = lemonId, amount = 25.0, unit = MeasurementUnit.ML),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = garlicId, amount = 5.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = oliveOilId, amount = 15.0, unit = MeasurementUnit.ML),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = saltId, amount = 0.0, unit = MeasurementUnit.G, isToTaste = true),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = pepperId, amount = 0.0, unit = MeasurementUnit.G, isToTaste = true),
                ),
            )

            // Receta 3: Bowl de avena, yogur y arándanos
            recipeDao.saveRecipeWithIngredients(
                recipe = RecipeEntity(
                    title = "Bowl de avena, yogur y fruta",
                    description = "Desayuno equilibrado de copos de avena hidratados con yogur griego cremoso, plátano maduro y arándanos.",
                    baseServings = 1,
                    prepTimeMin = 5,
                    cookTimeMin = 0,
                    tags = listOf("desayuno", "vegetariana", "sin cocción"),
                    steps = listOf(
                        "Mezclar los copos de avena con el yogur griego y un chorrito de agua en un cuenco hondo.",
                        "Cortar el plátano en rodajas y añadirlo por encima junto con los arándanos.",
                        "Espolvorear canela molida al gusto y servir al momento.",
                    ),
                    createdAt = now - 100_000L,
                    updatedAt = now - 100_000L,
                ),
                ingredients = listOf(
                    RecipeIngredientEntity(recipeId = 0, ingredientId = oatsId, amount = 50.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = yogurtId, amount = 150.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = bananaId, amount = 100.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = blueberriesId, amount = 50.0, unit = MeasurementUnit.G),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = waterId, amount = 40.0, unit = MeasurementUnit.ML),
                    RecipeIngredientEntity(recipeId = 0, ingredientId = cinnamonId, amount = 0.0, unit = MeasurementUnit.G, isToTaste = true),
                ),
            )
        }
    }
}
