package com.recetapp.data.model

import androidx.annotation.DrawableRes
import com.recetapp.R

enum class IngredientCategory(
    val displayNameEs: String,
    @param:DrawableRes val iconRes: Int,
) {
    MEAT("Carnes", R.drawable.ic_cat_meat),
    FISH("Pescados", R.drawable.ic_cat_fish),
    VEGETABLE("Verduras", R.drawable.ic_cat_vegetable),
    FRUIT("Frutas", R.drawable.ic_cat_fruit),
    DAIRY("Lácteos", R.drawable.ic_cat_dairy),
    GRAIN("Cereales", R.drawable.ic_cat_grain),
    LEGUME("Legumbres", R.drawable.ic_cat_legume),
    SPICE("Especias", R.drawable.ic_cat_spice),
    OIL_SAUCE("Aceites y salsas", R.drawable.ic_cat_oil_sauce),
    OTHER("Otros", R.drawable.ic_cat_other);

    companion object {
        fun fromString(raw: String?): IngredientCategory {
            if (raw.isNullOrBlank()) return OTHER
            return entries.firstOrNull { it.name.equals(raw.trim(), ignoreCase = true) } ?: OTHER
        }
    }
}
