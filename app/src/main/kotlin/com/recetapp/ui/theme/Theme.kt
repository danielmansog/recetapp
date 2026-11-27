package com.recetapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.recetapp.data.model.IngredientCategory

@Immutable
data class RecetAppExtraColors(
    val isDark: Boolean,
    val border: Color,
    val surfaceContainer: Color,
    val iconContainer: Color,
    val accentWarm: Color,
    val divider: Color,
    val kcalContainer: Color,
    val kcalContent: Color,
    val proteinContainer: Color,
    val proteinContent: Color,
    val carbsContainer: Color,
    val carbsContent: Color,
    val fatContainer: Color,
    val fatContent: Color,
)

private val LightExtraColors = RecetAppExtraColors(
    isDark = false,
    border = BorderLight,
    surfaceContainer = SurfaceContainerLight,
    iconContainer = SurfaceContainerLight,
    accentWarm = SecondaryLight,
    divider = BorderLight.copy(alpha = 0.7f),
    kcalContainer = KcalContainerLight,
    kcalContent = KcalContentLight,
    proteinContainer = ProteinContainerLight,
    proteinContent = ProteinContentLight,
    carbsContainer = CarbsContainerLight,
    carbsContent = CarbsContentLight,
    fatContainer = FatContainerLight,
    fatContent = FatContentLight,
)

private val DarkExtraColors = RecetAppExtraColors(
    isDark = true,
    border = BorderDark,
    surfaceContainer = SurfaceContainerDark,
    iconContainer = SurfaceContainerDark,
    accentWarm = SecondaryDark,
    divider = BorderDark.copy(alpha = 0.8f),
    kcalContainer = KcalContainerDark,
    kcalContent = KcalContentDark,
    proteinContainer = ProteinContainerDark,
    proteinContent = ProteinContentDark,
    carbsContainer = CarbsContainerDark,
    carbsContent = CarbsContentDark,
    fatContainer = FatContainerDark,
    fatContent = FatContentDark,
)

val LocalRecetAppColors = staticCompositionLocalOf { LightExtraColors }

private val LightColorScheme = lightColorScheme(
    primary = PrimaryLight,
    onPrimary = OnPrimaryLight,
    primaryContainer = PrimaryContainerLight,
    onPrimaryContainer = OnPrimaryContainerLight,
    secondary = SecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = SurfaceContainerLight,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = PrimaryLight,
    tertiaryContainer = PrimaryContainerLight,
    onTertiaryContainer = OnPrimaryContainerLight,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceContainerLight,
    onSurfaceVariant = TextSecondaryLight,
    surfaceContainer = SurfaceContainerLight,
    surfaceContainerLow = SurfaceLight,
    surfaceContainerHigh = SurfaceContainerLight,
    outline = BorderLight,
    outlineVariant = BorderLight,
    error = SecondaryLight,
    onError = Color.White,
)

private val DarkColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    secondary = SecondaryDark,
    onSecondary = Color(0xFF28120B),
    secondaryContainer = SurfaceContainerDark,
    onSecondaryContainer = TextPrimaryDark,
    tertiary = PrimaryDark,
    tertiaryContainer = PrimaryContainerDark,
    onTertiaryContainer = OnPrimaryContainerDark,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceContainerDark,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainer = SurfaceContainerDark,
    surfaceContainerLow = SurfaceDark,
    surfaceContainerHigh = SurfaceContainerDark,
    outline = BorderDark,
    outlineVariant = BorderDark,
    error = SecondaryDark,
    onError = Color(0xFF28120B),
)

object RecetAppThemeTokens {
    val extraColors: RecetAppExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRecetAppColors.current

    @Composable
    @ReadOnlyComposable
    fun categoryColors(category: IngredientCategory): Pair<Color, Color> {
        val dark = extraColors.isDark
        return when (category) {
            IngredientCategory.MEAT -> if (dark) Color(0xFF3A1E22) to Color(0xFFFCA5A5) else Color(0xFFFEE2E2) to Color(0xFF991B1B)
            IngredientCategory.FISH -> if (dark) Color(0xFF172C3D) to Color(0xFF7DD3FC) else Color(0xFFE0F2FE) to Color(0xFF075985)
            IngredientCategory.VEGETABLE -> if (dark) Color(0xFF153225) to Color(0xFF6EE7B7) else Color(0xFFDCFCE7) to Color(0xFF166534)
            IngredientCategory.FRUIT -> if (dark) Color(0xFF3A2219) to Color(0xFFFDBA74) else Color(0xFFFFEDD5) to Color(0xFF9A3412)
            IngredientCategory.DAIRY -> if (dark) Color(0xFF1E293B) to Color(0xFFBFDBFE) else Color(0xFFEFF6FF) to Color(0xFF1D4ED8)
            IngredientCategory.GRAIN -> if (dark) Color(0xFF332812) to Color(0xFFFDE68A) else Color(0xFFFEF3C7) to Color(0xFF92400E)
            IngredientCategory.LEGUME -> if (dark) Color(0xFF2B231D) to Color(0xFFD6B99E) else Color(0xFFF3ECE4) to Color(0xFF6B4423)
            IngredientCategory.SPICE -> if (dark) Color(0xFF2E1E38) to Color(0xFFD8B4FE) else Color(0xFFF3E8FF) to Color(0xFF6B21A8)
            IngredientCategory.OIL_SAUCE -> if (dark) Color(0xFF2E2C12) to Color(0xFFBEF264) else Color(0xFFECFCCB) to Color(0xFF3F6212)
            IngredientCategory.OTHER -> if (dark) Color(0xFF212830) to Color(0xFF94A3B8) else Color(0xFFEDF1F5) to Color(0xFF475569)
        }
    }
}

@Composable
fun RecetAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Dynamic color desactivado intencionalmente para mantener la identidad propia de RecetApp.
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(LocalRecetAppColors provides extraColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RecetAppTypography,
            content = content,
        )
    }
}
