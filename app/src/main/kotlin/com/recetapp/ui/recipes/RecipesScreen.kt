package com.recetapp.ui.recipes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import com.recetapp.domain.Formatters
import com.recetapp.ui.components.EditorialCard
import com.recetapp.ui.components.EditorialPillChip
import com.recetapp.ui.components.EditorialSearchBar
import com.recetapp.ui.components.RecipePhoto
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular

@Composable
fun RecipesScreen(
    viewModel: RecipesViewModel,
    imageLoader: ImageLoader,
    onRecipeClick: (Long) -> Unit,
    onCreateRecipeClick: () -> Unit,
    onGoToImportClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 20.dp,
            end = 20.dp,
            top = 20.dp,
            bottom = 28.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Recetario",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "${state.totalRecipesCount} ${if (state.totalRecipesCount == 1) "receta guardada" else "recetas guardadas"}",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Button(
                    onClick = onCreateRecipeClick,
                    shape = RoundedCornerShape(28.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text("Nueva")
                }
            }
        }

        item {
            EditorialSearchBar(
                query = state.query,
                onQueryChange = viewModel::onQueryChange,
                placeholder = "Buscar receta, ingrediente o etiqueta…",
            )
        }

        if (state.availableTags.isNotEmpty()) {
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item {
                        EditorialPillChip(
                            label = "Todas",
                            selected = state.selectedTag == null,
                            onClick = { viewModel.onTagSelected(null) },
                        )
                    }
                    items(state.availableTags, key = { it }) { tag ->
                        EditorialPillChip(
                            label = tag,
                            selected = state.selectedTag.equals(tag, ignoreCase = true),
                            onClick = { viewModel.onTagSelected(tag) },
                        )
                    }
                }
            }
        }

        if (state.recipes.isEmpty()) {
            item {
                EditorialCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 24.dp,
                ) {
                    Text(
                        text = if (state.totalRecipesCount == 0) {
                            "Tu recetario está vacío"
                        } else {
                            "Sin coincidencias"
                        },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (state.totalRecipesCount == 0) {
                            "Crea tu primera receta desde cero o pega un JSON generado por IA."
                        } else {
                            "Prueba con otro término de búsqueda o limpia los filtros activos."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (state.totalRecipesCount == 0) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onCreateRecipeClick,
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Text("Crear receta")
                            }
                            OutlinedButton(
                                onClick = onGoToImportClick,
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Text("Importar JSON")
                            }
                        }
                    }
                }
            }
        } else {
            items(state.recipes, key = { it.recipeWithIngredients.recipe.id }) { item ->
                RecipeModernCard(
                    item = item,
                    imageLoader = imageLoader,
                    onClick = { onRecipeClick(item.recipeWithIngredients.recipe.id) },
                )
            }
        }
    }
}

@Composable
private fun RecipeModernCard(
    item: RecipeCardItem,
    imageLoader: ImageLoader,
    onClick: () -> Unit,
) {
    val recipe = item.recipeWithIngredients.recipe
    val isDark = RecetAppThemeTokens.extraColors.isDark
    val overlayBg = if (isDark) Color(0xCC161B20) else Color(0xEBFFFFFF)

    EditorialCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = 12.dp,
        cornerRadius = 22.dp,
    ) {
        RecipePhoto(
            photoPath = recipe.photoPath,
            contentDescription = recipe.title,
            imageLoader = imageLoader,
            aspectRatio = 16f / 10f,
            maxHeight = 190.dp,
            cornerRadius = 16.dp,
            accentSeed = recipe.title,
            badgeOverlay = {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = overlayBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${Formatters.formatDuration(recipe.prepTimeMin, recipe.cookTimeMin)} · ${Formatters.formatServingsLabel(recipe.baseServings)}",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = overlayBg,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalFireDepartment,
                                contentDescription = null,
                                tint = RecetAppThemeTokens.extraColors.accentWarm,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "${Formatters.formatKcal(item.kcalPerServing)} kcal",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            },
        )

        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (recipe.description.isNotBlank()) {
                Text(
                    text = recipe.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (recipe.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    recipe.tags.take(3).forEach { tag ->
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = RecetAppThemeTokens.extraColors.surfaceContainer,
                        ) {
                            Text(
                                text = tag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
