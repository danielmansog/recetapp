package com.recetapp.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.recetapp.domain.Formatters
import com.recetapp.domain.NutritionSummary
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular

@Composable
fun NutritionSummaryRow(
    title: String,
    nutrition: NutritionSummary,
    modifier: Modifier = Modifier,
) {
    val colors = RecetAppThemeTokens.extraColors
    EditorialCard(
        modifier = modifier.fillMaxWidth(),
        contentPadding = 14.dp,
        cornerRadius = 20.dp,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MacroTile(
                label = "Kcal",
                value = Formatters.formatKcal(nutrition.kcal),
                containerColor = colors.kcalContainer,
                contentColor = colors.kcalContent,
                modifier = Modifier.weight(1f),
            )
            MacroTile(
                label = "Prot",
                value = Formatters.formatMacroGrams(nutrition.protein),
                containerColor = colors.proteinContainer,
                contentColor = colors.proteinContent,
                modifier = Modifier.weight(1f),
            )
            MacroTile(
                label = "Carb",
                value = Formatters.formatMacroGrams(nutrition.carbs),
                containerColor = colors.carbsContainer,
                contentColor = colors.carbsContent,
                modifier = Modifier.weight(1f),
            )
            MacroTile(
                label = "Grasa",
                value = Formatters.formatMacroGrams(nutrition.fat),
                containerColor = colors.fatContainer,
                contentColor = colors.fatContent,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun MacroTile(
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(containerColor)
            .padding(horizontal = 6.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.tabular(),
            color = contentColor,
            maxLines = 1,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor.copy(alpha = 0.85f),
            maxLines = 1,
        )
    }
}
