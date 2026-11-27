package com.recetapp.ui.detail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import com.recetapp.domain.Formatters
import com.recetapp.ui.components.EditorialCard
import com.recetapp.ui.components.HairlineDivider
import com.recetapp.ui.components.IngredientIcon
import com.recetapp.ui.components.NutritionSummaryRow
import com.recetapp.ui.components.RecipePhoto
import com.recetapp.ui.components.ServingsPillSelector
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeDetailScreen(
    viewModel: RecipeDetailViewModel,
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    onEditClick: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }

    val saveJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportRecipeJson()
                if (json != null) {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                            it.write(json)
                        }
                    }
                    snackbarHostState.showSnackbar("Receta exportada en formato JSON.")
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {},
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Volver",
                        )
                    }
                },
                actions = {
                    val recipe = state.recipeWithIngredients?.recipe
                    if (recipe != null) {
                        Box {
                            IconButton(onClick = { showExportMenu = true }) {
                                Icon(
                                    imageVector = Icons.Outlined.IosShare,
                                    contentDescription = "Exportar JSON",
                                )
                            }
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Copiar JSON al portapapeles") },
                                    onClick = {
                                        showExportMenu = false
                                        scope.launch {
                                            val json = viewModel.exportRecipeJson()
                                            if (json != null) {
                                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cm.setPrimaryClip(ClipData.newPlainText("Receta JSON", json))
                                                snackbarHostState.showSnackbar("JSON copiado al portapapeles.")
                                            }
                                        }
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text("Guardar archivo .json") },
                                    onClick = {
                                        showExportMenu = false
                                        val safeName = recipe.title
                                            .lowercase()
                                            .replace(Regex("[^a-z0-9]+"), "_")
                                            .trim('_')
                                            .ifBlank { "receta" }
                                        saveJsonLauncher.launch("$safeName.json")
                                    },
                                )
                            }
                        }
                        IconButton(onClick = { onEditClick(recipe.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Editar receta",
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Eliminar receta",
                                tint = RecetAppThemeTokens.extraColors.accentWarm,
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        val data = state.recipeWithIngredients
        val scaled = state.scaledNutrition

        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Cargando receta…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else if (data == null || scaled == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No se encontró la receta.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val recipe = data.recipe
            val overlayBg = if (RecetAppThemeTokens.extraColors.isDark) Color(0xCC161B20) else Color(0xEBFFFFFF)
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item {
                    RecipePhoto(
                        photoPath = recipe.photoPath,
                        contentDescription = recipe.title,
                        imageLoader = imageLoader,
                        aspectRatio = 16f / 10f,
                        maxHeight = 230.dp,
                        cornerRadius = 22.dp,
                        accentSeed = recipe.title,
                        badgeOverlay = {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = overlayBg,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Prep ${recipe.prepTimeMin} min · Cocción ${recipe.cookTimeMin} min · Base ${Formatters.formatServingsLabel(recipe.baseServings)}",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        },
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = recipe.title,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (recipe.description.isNotBlank()) {
                            Text(
                                text = recipe.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (recipe.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                recipe.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = RecetAppThemeTokens.extraColors.surfaceContainer,
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    EditorialCard(contentPadding = 14.dp) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Comensales",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = if (state.selectedServings == recipe.baseServings) {
                                        "Receta original"
                                    } else {
                                        "Escalado a ${Formatters.formatServingsLabel(state.selectedServings)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            ServingsPillSelector(
                                servings = state.selectedServings,
                                onDecrement = viewModel::decrementServings,
                                onIncrement = viewModel::incrementServings,
                            )
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        NutritionSummaryRow(
                            title = "Por ración",
                            nutrition = scaled.perServing,
                        )
                        NutritionSummaryRow(
                            title = "Total de la receta (${Formatters.formatServingsLabel(scaled.selectedServings)})",
                            nutrition = scaled.total,
                        )
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Ingredientes",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        EditorialCard(contentPadding = 14.dp) {
                            scaled.scaledIngredients.forEachIndexed { index, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    IngredientIcon(
                                        category = item.ingredient.category,
                                        customSvgPath = item.ingredient.customSvgPath,
                                        imageLoader = imageLoader,
                                        size = 42.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.ingredient.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = if (item.recipeIngredient.isToTaste) {
                                                "Opcional / sin aporte"
                                            } else {
                                                "${Formatters.formatKcal(item.nutrition.kcal)} kcal"
                                            },
                                            style = MaterialTheme.typography.bodySmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    AnimatedContent(
                                        targetState = if (item.scaledAmount == null) {
                                            "Al gusto"
                                        } else {
                                            Formatters.formatAmount(item.scaledAmount, item.recipeIngredient.unit)
                                        },
                                        label = "scaled_amount_${item.ingredient.id}",
                                    ) { amountText ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (item.scaledAmount == null) {
                                                RecetAppThemeTokens.extraColors.surfaceContainer
                                            } else {
                                                MaterialTheme.colorScheme.primaryContainer
                                            },
                                        ) {
                                            Text(
                                                text = amountText,
                                                style = MaterialTheme.typography.labelLarge.tabular(),
                                                color = if (item.scaledAmount == null) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            )
                                        }
                                    }
                                }
                                if (index < scaled.scaledIngredients.lastIndex) {
                                    HairlineDivider()
                                }
                            }
                        }
                    }
                }

                if (recipe.steps.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Preparación",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            recipe.steps.forEachIndexed { index, stepText ->
                                val isDone = index in state.checkedSteps
                                EditorialCard(
                                    onClick = { viewModel.toggleStepChecked(index) },
                                    containerColor = if (isDone) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    contentPadding = 14.dp,
                                    cornerRadius = 18.dp,
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Surface(
                                            modifier = Modifier.size(30.dp),
                                            shape = CircleShape,
                                            color = if (isDone) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                RecetAppThemeTokens.extraColors.surfaceContainer
                                            },
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                if (isDone) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Check,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.onPrimary,
                                                        modifier = Modifier.size(16.dp),
                                                    )
                                                } else {
                                                    Text(
                                                        text = "${index + 1}",
                                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = stepText,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                            ),
                                            color = if (isDone) {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(24.dp)) }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar receta") },
            text = { Text("Se borrará la receta y su foto local de forma permanente.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteRecipe(onBack)
                    },
                ) {
                    Text(
                        text = "Eliminar",
                        color = RecetAppThemeTokens.extraColors.accentWarm,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancelar")
                }
            },
        )
    }
}
