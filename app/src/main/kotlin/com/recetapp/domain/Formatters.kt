package com.recetapp.domain

import com.recetapp.data.model.MeasurementUnit
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale
import kotlin.math.roundToInt

object Formatters {
    private val esSymbols = DecimalFormatSymbols(Locale.forLanguageTag("es-ES")).apply {
        decimalSeparator = ','
    }
    private val oneDecimalFormat = DecimalFormat("0.#", esSymbols)

    fun formatAmount(amount: Double, unit: MeasurementUnit): String {
        val rounded = (amount * 10.0).roundToInt() / 10.0
        return "${oneDecimalFormat.format(rounded)} ${unit.label}"
    }

    fun formatKcal(kcal: Double): String {
        return "${kcal.roundToInt()}"
    }

    fun formatMacroGrams(grams: Double): String {
        val rounded = (grams * 10.0).roundToInt() / 10.0
        return "${oneDecimalFormat.format(rounded)} g"
    }

    fun formatDuration(prepMin: Int, cookMin: Int): String {
        val total = (prepMin.coerceAtLeast(0) + cookMin.coerceAtLeast(0))
        return when {
            total <= 0 -> "Sin tiempo"
            total < 60 -> "$total min"
            total % 60 == 0 -> "${total / 60} h"
            else -> "${total / 60} h ${total % 60} min"
        }
    }

    fun formatServingsLabel(servings: Int): String {
        return if (servings == 1) "1 ración" else "$servings raciones"
    }

    fun formatMatchPercentage(percentage: Double): String {
        return "${percentage.roundToInt()}%"
    }
}
