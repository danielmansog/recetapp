package com.recetapp.ui.pantry

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.domain.Formatters
import com.recetapp.ui.components.EditorialCard
import com.recetapp.ui.components.EditorialPillChip
import com.recetapp.ui.components.EditorialSearchBar
import com.recetapp.ui.components.IngredientIcon
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular

@Composable
fun PantryScreen(
    viewModel: PantryViewModel,
    imageLoader: ImageLoader,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    var editingTarget by remember { mutableStateOf<IngredientEntity?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage) {
        val msg = state.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Despensa",
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "${state.totalCount} ingredientes · ${state.basicsCount} básicos",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { showCreateSheet = true },
                        shape = RoundedCornerShape(28.dp),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 11.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Nuevo")
                    }
                }
            }

            item {
                EditorialSearchBar(
                    query = state.query,
                    onQueryChange = viewModel::onQueryChange,
                    placeholder = "Buscar ingrediente…",
                )
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 4.dp),
                ) {
                    item {
                        EditorialPillChip(
                            label = "Todos",
                            selected = state.filter == PantryFilter.All,
                            onClick = { viewModel.onFilterChange(PantryFilter.All) },
                        )
                    }
                    item {
                        EditorialPillChip(
                            label = "Básicos",
                            selected = state.filter == PantryFilter.BasicsOnly,
                            onClick = { viewModel.onFilterChange(PantryFilter.BasicsOnly) },
                        )
                    }
                    items(IngredientCategory.entries, key = { it.name }) { cat ->
                        EditorialPillChip(
                            label = cat.displayNameEs,
                            selected = (state.filter as? PantryFilter.ByCategory)?.category == cat,
                            onClick = { viewModel.onFilterChange(PantryFilter.ByCategory(cat)) },
                        )
                    }
                }
            }

            items(state.ingredients, key = { it.id }) { ingredient ->
                EditorialCard(
                    onClick = { editingTarget = ingredient },
                    contentPadding = 12.dp,
                    cornerRadius = 18.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IngredientIcon(
                            category = ingredient.category,
                            customSvgPath = ingredient.customSvgPath,
                            imageLoader = imageLoader,
                            size = 44.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ingredient.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${ingredient.category.displayNameEs} · ${Formatters.formatKcal(ingredient.kcalPer100)} kcal · ${Formatters.formatMacroGrams(ingredient.proteinPer100)} prot",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            onClick = { viewModel.togglePantryBasic(ingredient) },
                            shape = RoundedCornerShape(20.dp),
                            color = if (ingredient.isPantryBasic) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                RecetAppThemeTokens.extraColors.surfaceContainer
                            },
                        ) {
                            Text(
                                text = if (ingredient.isPantryBasic) "Básico" else "Marcar básico",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ingredient.isPantryBasic) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet || editingTarget != null) {
        IngredientEditorSheet(
            initialIngredient = editingTarget,
            imageLoader = imageLoader,
            onImportSvg = viewModel::importSvg,
            onDiscardUnsavedSvg = viewModel::deleteLocalFileIfUnused,
            onSave = { id, name, category, customSvgPath, kcal, protein, carbs, fat, isBasic, onResult ->
                viewModel.saveIngredient(
                    ingredientId = id,
                    rawName = name,
                    category = category,
                    customSvgPath = customSvgPath,
                    kcal = kcal,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    isPantryBasic = isBasic,
                    onComplete = onResult,
                )
            },
            onDelete = { ing, onResult ->
                viewModel.deleteIngredient(ing, onResult)
            },
            onDismiss = {
                showCreateSheet = false
                editingTarget = null
            },
        )
    }
}
