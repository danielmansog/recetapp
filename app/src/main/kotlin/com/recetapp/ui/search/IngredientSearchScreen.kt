package com.recetapp.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import com.recetapp.data.model.IngredientCategory
import com.recetapp.domain.Formatters
import com.recetapp.domain.MatchMode
import com.recetapp.ui.components.EditorialCard
import com.recetapp.ui.components.EditorialPillChip
import com.recetapp.ui.components.EditorialSearchBar
import com.recetapp.ui.components.IngredientIcon
import com.recetapp.ui.components.ModernSegmentedToggle
import com.recetapp.ui.components.RecipePhoto
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun IngredientSearchScreen(
    viewModel: IngredientSearchViewModel,
    imageLoader: ImageLoader,
    onRecipeClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Buscar",
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "Encuentra recetas según los ingredientes que tienes ahora.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            EditorialCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = "Incluir básicos de despensa",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (state.includePantryBasics) {
                                "${state.pantryBasicsCount} básicos incluidos automáticamente"
                            } else {
                                "Básicos de despensa desactivados"
                            },
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = state.includePantryBasics,
                        onCheckedChange = viewModel::onToggleIncludePantryBasics,
                    )
                }
            }
        }

        item {
            ModernSegmentedToggle(
                leftLabel = "Coincidencia 100%",
                rightLabel = "Coincidencia parcial",
                isLeftSelected = state.matchMode == MatchMode.EXACT_100,
                onSelectLeft = { viewModel.onMatchModeSelected(MatchMode.EXACT_100) },
                onSelectRight = { viewModel.onMatchModeSelected(MatchMode.PARTIAL) },
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "INGREDIENTES DISPONIBLES (${state.selectedIngredientIds.size})",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.selectedIngredientIds.isNotEmpty()) {
                        TextButton(onClick = viewModel::clearSelection) {
                            Text("Limpiar")
                        }
                    }
                }

                EditorialSearchBar(
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    placeholder = "Filtrar ingredientes…",
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        EditorialPillChip(
                            label = "Todos",
                            selected = state.selectedCategory == null,
                            onClick = { viewModel.onCategorySelected(null) },
                        )
                    }
                    items(IngredientCategory.entries, key = { it.name }) { cat ->
                        EditorialPillChip(
                            label = cat.displayNameEs,
                            selected = state.selectedCategory == cat,
                            onClick = { viewModel.onCategorySelected(cat) },
                        )
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.visibleIngredients.forEach { ing ->
                        val selected = ing.id in state.selectedIngredientIds
                        Surface(
                            onClick = { viewModel.onToggleIngredient(ing.id) },
                            shape = RoundedCornerShape(24.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            shadowElevation = if (selected || RecetAppThemeTokens.extraColors.isDark) 0.dp else 1.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 7.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                IngredientIcon(
                                    category = ing.category,
                                    customSvgPath = ing.customSvgPath,
                                    imageLoader = imageLoader,
                                    size = 26.dp,
                                    containerColor = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                                    } else {
                                        null
                                    },
                                    tint = if (selected) MaterialTheme.colorScheme.onPrimary else null,
                                )
                                Text(
                                    text = ing.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "RESULTADOS (${state.results.size})",
                style = MaterialTheme.typography.labelSmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (state.results.isEmpty()) {
            item {
                EditorialCard(contentPadding = 20.dp) {
                    Text(
                        text = if (state.matchMode == MatchMode.EXACT_100) {
                            "Ninguna receta al 100% todavía"
                        } else {
                            "Selecciona algún ingrediente"
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.matchMode == MatchMode.EXACT_100) {
                            "Prueba seleccionando más ingredientes o cambia a Coincidencia parcial para ver qué te falta."
                        } else {
                            "Marca los ingredientes que tienes a mano para ordenar las recetas por porcentaje de coincidencia."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items(state.results, key = { it.matchResult.recipeWithIngredients.recipe.id }) { item ->
                val recipe = item.matchResult.recipeWithIngredients.recipe
                val colors = RecetAppThemeTokens.extraColors
                EditorialCard(
                    onClick = { onRecipeClick(recipe.id) },
                    contentPadding = 12.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        RecipePhoto(
                            photoPath = recipe.photoPath,
                            contentDescription = recipe.title,
                            imageLoader = imageLoader,
                            aspectRatio = 4f / 3f,
                            maxHeight = 76.dp,
                            cornerRadius = 14.dp,
                            accentSeed = recipe.title,
                            modifier = Modifier.width(96.dp),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = recipe.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                                )
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (item.matchResult.isFullMatch) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        colors.kcalContainer
                                    },
                                ) {
                                    Text(
                                        text = Formatters.formatMatchPercentage(item.matchResult.matchPercentage),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = if (item.matchResult.isFullMatch) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            colors.kcalContent
                                        },
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = "${Formatters.formatKcal(item.kcalPerServing)} kcal / rac · ${item.matchResult.matchedCount}/${item.matchResult.requiredCount} ingredientes",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (item.missingSummary.isNotEmpty()) {
                                Text(
                                    text = item.missingSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.accentWarm,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
