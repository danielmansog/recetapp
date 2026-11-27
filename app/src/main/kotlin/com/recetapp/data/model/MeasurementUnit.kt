package com.recetapp.data.model

enum class MeasurementUnit(val label: String) {
    G("g"),
    ML("ml");

    companion object {
        fun fromString(raw: String?): MeasurementUnit {
            if (raw.isNullOrBlank()) return G
            return when (raw.trim().lowercase()) {
                "ml", "mililitros", "milliliters" -> ML
                else -> G
            }
        }
    }
}
