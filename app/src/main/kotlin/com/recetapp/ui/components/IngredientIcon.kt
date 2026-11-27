package com.recetapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import com.recetapp.data.model.IngredientCategory
import com.recetapp.ui.theme.RecetAppThemeTokens
import java.io.File

@Composable
fun IngredientIcon(
    category: IngredientCategory,
    customSvgPath: String?,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
    containerColor: Color? = null,
    tint: Color? = null,
) {
    val hasSvg = !customSvgPath.isNullOrBlank() && File(customSvgPath).exists()
    val shape = RoundedCornerShape(13.dp)
    val (defaultBg, defaultTint) = RecetAppThemeTokens.categoryColors(category)
    val resolvedBg = containerColor ?: defaultBg
    val resolvedTint = tint ?: defaultTint

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(resolvedBg),
        contentAlignment = Alignment.Center,
    ) {
        if (hasSvg) {
            AsyncImage(
                model = File(customSvgPath),
                imageLoader = imageLoader,
                contentDescription = category.displayNameEs,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size * 0.56f),
            )
        } else {
            Icon(
                painter = painterResource(id = category.iconRes),
                contentDescription = category.displayNameEs,
                tint = resolvedTint,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}
