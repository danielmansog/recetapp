package com.recetapp.data.local.converter

import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomConvertersTest {
    private val converters = RoomConverters()

    @Test
    fun roundTripsStringListAndFallsBackOnInvalidJson() {
        val original = listOf("Paso 1", "Paso 2 con \"comillas\"")
        val encoded = converters.fromStringList(original)
        assertEquals(original, converters.toStringList(encoded))
        assertEquals(emptyList<String>(), converters.toStringList("not-json"))
    }

    @Test
    fun mapsCategoryAndUnitWithSafeFallbacks() {
        assertEquals(IngredientCategory.OIL_SAUCE, converters.toCategory("OIL_SAUCE"))
        assertEquals(IngredientCategory.OTHER, converters.toCategory("UNKNOWN_CAT"))
        assertEquals(MeasurementUnit.ML, converters.toUnit("ML"))
        assertEquals(MeasurementUnit.G, converters.toUnit("unknown"))
    }
}
