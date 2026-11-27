package com.recetapp.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class IngredientNameNormalizerTest {
    @Test
    fun normalizeTrimsCollapsesWhitespaceAndLowercases() {
        assertEquals("pechuga de pollo", IngredientNameNormalizer.normalize("  Pechuga   de   POLLO  "))
        assertEquals("aceite de oliva", IngredientNameNormalizer.normalize("\tAceite\n de  oliva "))
        assertEquals("", IngredientNameNormalizer.normalize("   "))
    }

    @Test
    fun formatDisplayNameCleansWhitespaceAndCapitalizesFirstLetter() {
        assertEquals("Pechuga de pollo", IngredientNameNormalizer.formatDisplayName("  pechuga   de  pollo "))
        assertEquals("Aceite de Oliva", IngredientNameNormalizer.formatDisplayName("Aceite de Oliva"))
    }
}
