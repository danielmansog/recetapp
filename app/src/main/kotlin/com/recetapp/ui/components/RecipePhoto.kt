package com.recetapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import coil.compose.AsyncImage
import com.recetapp.R
import com.recetapp.ui.theme.RecetAppThemeTokens
import java.io.File
import kotlin.math.abs

@Composable
fun RecipePhoto(
    photoPath: String?,
    contentDescription: String,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
    aspectRatio: Float = 16f / 10f,
    maxHeight: Dp = 200.dp,
    cornerRadius: Dp = 18.dp,
    accentSeed: String = contentDescription,
    badgeOverlay: (@Composable BoxScope.() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val fileExists = !photoPath.isNullOrBlank() && File(photoPath).exists()
    val isDark = RecetAppThemeTokens.extraColors.isDark

    val paletteIndex = abs(accentSeed.hashCode()) % 3
    val (gradStart, gradEnd, iconTint) = when (paletteIndex) {
        0 -> if (isDark) {
            Triple(Color(0xFF1A332A), Color(0xFF13221D), Color(0xFF6EE7B7))
        } else {
            Triple(Color(0xFFDDF3E9), Color(0xFFEBF7F1), Color(0xFF1B6B4A))
        }
        1 -> if (isDark) {
            Triple(Color(0xFF35221C), Color(0xFF231815), Color(0xFFFDA488))
        } else {
            Triple(Color(0xFFFCE8DF), Color(0xFFFDF3EE), Color(0xFFC24124))
        }
        else -> if (isDark) {
            Triple(Color(0xFF1C293B), Color(0xFF141D29), Color(0xFF93C5FD))
        } else {
            Triple(Color(0xFFE2ECFB), Color(0xFFF0F5FD), Color(0xFF2563EB))
        }
    }

    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
    ) {
        val computedHeight = (maxWidth / aspectRatio).coerceAtMost(maxHeight)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(computedHeight)
                .clip(shape)
                .background(Brush.linearGradient(listOf(gradStart, gradEnd))),
            contentAlignment = Alignment.Center,
        ) {
            if (fileExists) {
                AsyncImage(
                    model = File(photoPath),
                    imageLoader = imageLoader,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                // Soft modern decorative orbs
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 24.dp, y = (-24).dp)
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isDark) 0.05f else 0.45f)),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-20).dp, y = 26.dp)
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(iconTint.copy(alpha = if (isDark) 0.08f else 0.08f)),
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = if (isDark) 0.10f else 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_dish_placeholder),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(28.dp),
                    )
                }
            }

            if (badgeOverlay != null) {
                badgeOverlay()
            }
        }
    }
}
