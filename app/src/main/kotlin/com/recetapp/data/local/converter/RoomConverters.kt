package com.recetapp.data.local.converter

import androidx.room.TypeConverter
import com.recetapp.data.model.IngredientCategory
import com.recetapp.data.model.MeasurementUnit
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class RoomConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromStringList(value: List<String>?): String {
        return json.encodeToString(value ?: emptyList())
    }

    @TypeConverter
    fun toStringList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromCategory(category: IngredientCategory?): String {
        return (category ?: IngredientCategory.OTHER).name
    }

    @TypeConverter
    fun toCategory(raw: String?): IngredientCategory {
        return IngredientCategory.fromString(raw)
    }

    @TypeConverter
    fun fromUnit(unit: MeasurementUnit?): String {
        return (unit ?: MeasurementUnit.G).name
    }

    @TypeConverter
    fun toUnit(raw: String?): MeasurementUnit {
        return MeasurementUnit.fromString(raw)
    }
}
