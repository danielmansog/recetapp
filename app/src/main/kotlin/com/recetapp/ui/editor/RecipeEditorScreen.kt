package com.recetapp.ui.editor

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.ImageLoader
import com.recetapp.data.model.MeasurementUnit
import com.recetapp.ui.components.EditorialCard
import com.recetapp.ui.components.EditorialPillChip
import com.recetapp.ui.components.EditorialSearchBar
import com.recetapp.ui.components.HairlineDivider
import com.recetapp.ui.components.IngredientIcon
import com.recetapp.ui.components.RecipePhoto
import com.recetapp.ui.components.ServingsPillSelector
import com.recetapp.ui.pantry.IngredientEditorSheet
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeEditorScreen(
    viewModel: RecipeEditorViewModel,
    imageLoader: ImageLoader,
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val catalogIngredients by viewModel.catalogIngredients.collectAsStateWithLifecycle()

    var showIngredientPicker by remember { mutableStateOf(false) }
    var showCreateIngredient by remember { mutableStateOf(false) }
    var pickerQuery by remember { mutableStateOf("") }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            viewModel.onPhotoPicked(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture(),
    ) { success ->
        viewModel.onCameraResult(success)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                title = {
                    Text(
                        text = if (state.isEditing) "Editar receta" else "Nueva receta",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Cancelar",
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.saveRecipe(onSaved) },
                        enabled = !state.isSaving,
                    ) {
                        Text(
                            text = if (state.isSaving) "Guardando…" else "Guardar",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (state.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                Text("Cargando…", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                if (state.errorMessage != null) {
                    item {
                        EditorialCard(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentPadding = 12.dp,
                        ) {
                            Text(
                                text = state.errorMessage!!,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RecetAppThemeTokens.extraColors.accentWarm,
                            )
                        }
                    }
                }

                // Foto del plato
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        RecipePhoto(
                            photoPath = state.photoPath,
                            contentDescription = state.title.ifBlank { "Foto del plato" },
                            imageLoader = imageLoader,
                            aspectRatio = 16f / 10f,
                            cornerRadius = 14.dp,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = {
                                    galleryPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                    )
                                },
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Galería")
                            }
                            OutlinedButton(
                                onClick = {
                                    val uri = viewModel.prepareTempCameraUri()
                                    cameraLauncher.launch(uri)
                                },
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Cámara")
                            }
                            if (state.photoPath != null) {
                                TextButton(onClick = viewModel::removePhoto) {
                                    Text(
                                        text = "Quitar",
                                        color = RecetAppThemeTokens.extraColors.accentWarm,
                                    )
                                }
                            }
                        }
                    }
                }

                // Datos básicos
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = viewModel::onTitleChange,
                            label = { Text("Título de la receta *") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = state.description,
                            onValueChange = viewModel::onDescriptionChange,
                            label = { Text("Descripción") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Raciones base",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            ServingsPillSelector(
                                servings = state.baseServings,
                                onDecrement = viewModel::decrementServings,
                                onIncrement = viewModel::incrementServings,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            OutlinedTextField(
                                value = state.prepTimeText,
                                onValueChange = viewModel::onPrepTimeChange,
                                label = { Text("Prep (min)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = state.cookTimeText,
                                onValueChange = viewModel::onCookTimeChange,
                                label = { Text("Cocción (min)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Etiquetas
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "ETIQUETAS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = state.newTagText,
                                onValueChange = viewModel::onNewTagTextChange,
                                label = { Text("Añadir etiqueta") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = viewModel::addTag,
                                shape = RoundedCornerShape(24.dp),
                            ) {
                                Text("Añadir")
                            }
                        }
                        if (state.tags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                state.tags.forEach { tag ->
                                    Surface(
                                        shape = RoundedCornerShape(24.dp),
                                        color = RecetAppThemeTokens.extraColors.surfaceContainer,
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(tag, style = MaterialTheme.typography.labelMedium)
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = "Quitar etiqueta",
                                                modifier = Modifier
                                                    .size(16.dp)
                                                    .clickable { viewModel.removeTag(tag) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Ingredientes
                item {
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Ingredientes",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        OutlinedButton(
                            onClick = { showIngredientPicker = true },
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Añadir")
                        }
                    }
                }

                if (state.ingredients.isEmpty()) {
                    item {
                        Text(
                            text = "Todavía no has añadido ingredientes a esta receta.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(state.ingredients, key = { it.ingredient.id }) { item ->
                        EditorialCard(contentPadding = 12.dp) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IngredientIcon(
                                    category = item.ingredient.category,
                                    customSvgPath = item.ingredient.customSvgPath,
                                    imageLoader = imageLoader,
                                    size = 36.dp,
                                )
                                Text(
                                    text = item.ingredient.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { viewModel.removeIngredient(item.ingredient.id) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Quitar ingrediente",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = if (item.isToTaste) "Al gusto" else item.amountText,
                                    onValueChange = { viewModel.updateIngredientAmount(item.ingredient.id, it) },
                                    enabled = !item.isToTaste,
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    textStyle = MaterialTheme.typography.bodyMedium.tabular(),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                )
                                EditorialPillChip(
                                    label = if (item.unit == MeasurementUnit.G) "g" else "ml",
                                    selected = !item.isToTaste,
                                    onClick = {
                                        if (!item.isToTaste) viewModel.toggleIngredientUnit(item.ingredient.id)
                                    },
                                )
                                FilterChip(
                                    selected = item.isToTaste,
                                    onClick = { viewModel.toggleIngredientToTaste(item.ingredient.id) },
                                    label = { Text("Al gusto") },
                                    shape = RoundedCornerShape(24.dp),
                                )
                            }
                        }
                    }
                }

                // Pasos
                item {
                    HairlineDivider()
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Preparación",
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        OutlinedButton(
                            onClick = viewModel::addStep,
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Paso")
                        }
                    }
                }

                items(state.steps.size) { index ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = state.steps[index],
                            onValueChange = { viewModel.updateStep(index, it) },
                            label = { Text("Paso ${index + 1}") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f),
                        )
                        Column {
                            IconButton(
                                onClick = { viewModel.moveStep(index, -1) },
                                enabled = index > 0,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.ArrowUpward, contentDescription = "Subir", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { viewModel.moveStep(index, 1) },
                                enabled = index < state.steps.lastIndex,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.ArrowDownward, contentDescription = "Bajar", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { viewModel.removeStep(index) },
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Outlined.Close, contentDescription = "Eliminar paso", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = { viewModel.saveRecipe(onSaved) },
                        enabled = !state.isSaving,
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(if (state.isEditing) "Guardar cambios" else "Guardar receta")
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }

    if (showIngredientPicker) {
        val addedIds = state.ingredients.map { it.ingredient.id }.toSet()
        val filtered = catalogIngredients.filter {
            pickerQuery.isBlank() || it.displayName.contains(pickerQuery.trim(), ignoreCase = true)
        }
        ModalBottomSheet(
            onDismissRequest = { showIngredientPicker = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Elegir ingrediente",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    TextButton(
                        onClick = {
                            showIngredientPicker = false
                            showCreateIngredient = true
                        },
                    ) {
                        Text("+ Crear nuevo")
                    }
                }
                EditorialSearchBar(
                    query = pickerQuery,
                    onQueryChange = { pickerQuery = it },
                    placeholder = "Buscar en el catálogo…",
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp),
                ) {
                    items(filtered, key = { it.id }) { ing ->
                        val alreadyAdded = ing.id in addedIds
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !alreadyAdded) {
                                    viewModel.addIngredient(ing)
                                    showIngredientPicker = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            IngredientIcon(
                                category = ing.category,
                                customSvgPath = ing.customSvgPath,
                                imageLoader = imageLoader,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ing.displayName,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    text = "${ing.category.displayNameEs} · ${ing.kcalPer100.toInt()} kcal/100",
                                    style = MaterialTheme.typography.bodySmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (alreadyAdded) {
                                Text(
                                    text = "Añadido",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        HairlineDivider()
                    }
                }
            }
        }
    }

    if (showCreateIngredient) {
        IngredientEditorSheet(
            initialIngredient = null,
            imageLoader = imageLoader,
            onSave = { _, name, category, _, kcal, protein, carbs, fat, isBasic, onResult ->
                viewModel.createAndAddIngredient(
                    rawName = name,
                    category = category,
                    kcal = kcal,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    isPantryBasic = isBasic,
                    onResult = onResult,
                )
            },
            onDismiss = { showCreateIngredient = false },
        )
    }
}
