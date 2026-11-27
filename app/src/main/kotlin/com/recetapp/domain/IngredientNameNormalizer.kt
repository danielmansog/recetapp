package com.recetapp.domain

import java.util.Locale

object IngredientNameNormalizer {
    private val esLocale = Locale.forLanguageTag("es-ES")
    private val whitespaceRegex = Regex("\\s+")

    fun normalize(raw: String): String {
        return raw.trim()
            .replace(whitespaceRegex, " ")
            .lowercase(esLocale)
    }

    fun formatDisplayName(raw: String): String {
        val cleaned = raw.trim().replace(whitespaceRegex, " ")
        if (cleaned.isEmpty()) return ""
        return cleaned.replaceFirstChar { ch ->
            if (ch.isLowerCase()) ch.titlecase(esLocale) else ch.toString()
        }
    }
}
