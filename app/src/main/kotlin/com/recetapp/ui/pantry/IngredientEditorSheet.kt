package com.recetapp.ui.pantry

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.ImageLoader
import com.recetapp.data.local.entity.IngredientEntity
import com.recetapp.data.model.IngredientCategory
import com.recetapp.ui.components.EditorialPillChip
import com.recetapp.ui.components.HairlineDivider
import com.recetapp.ui.components.IngredientIcon
import com.recetapp.ui.theme.RecetAppThemeTokens
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun IngredientEditorSheet(
    initialIngredient: IngredientEntity?,
    imageLoader: ImageLoader,
    onImportSvg: (suspend (android.net.Uri) -> Result<String>)? = null,
    onDiscardUnsavedSvg: ((newPath: String?, originalPath: String?) -> Unit)? = null,
    onSave: (
        id: Long?,
        name: String,
        category: IngredientCategory,
        customSvgPath: String?,
        kcal: Double,
        protein: Double,
        carbs: Double,
        fat: Double,
        isPantryBasic: Boolean,
        onResult: (String?) -> Unit,
    ) -> Unit,
    onDelete: ((IngredientEntity, onResult: (String?) -> Unit) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    var name by remember(initialIngredient) { mutableStateOf(initialIngredient?.displayName ?: "") }
    var category by remember(initialIngredient) { mutableStateOf(initialIngredient?.category ?: IngredientCategory.OTHER) }
    var customSvgPath by remember(initialIngredient) { mutableStateOf(initialIngredient?.customSvgPath) }
    var kcalText by remember(initialIngredient) { mutableStateOf(formatNum(initialIngredient?.kcalPer100)) }
    var proteinText by remember(initialIngredient) { mutableStateOf(formatNum(initialIngredient?.proteinPer100)) }
    var carbsText by remember(initialIngredient) { mutableStateOf(formatNum(initialIngredient?.carbsPer100)) }
    var fatText by remember(initialIngredient) { mutableStateOf(formatNum(initialIngredient?.fatPer100)) }
    var isPantryBasic by remember(initialIngredient) { mutableStateOf(initialIngredient?.isPantryBasic ?: false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val svgPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null && onImportSvg != null) {
            scope.launch {
                onImportSvg(uri)
                    .onSuccess { newPath ->
                        onDiscardUnsavedSvg?.invoke(customSvgPath, initialIngredient?.customSvgPath)
                        customSvgPath = newPath
                        errorMessage = null
                    }
                    .onFailure { err ->
                        errorMessage = err.message ?: "No se pudo cargar el archivo SVG."
                    }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onDiscardUnsavedSvg?.invoke(customSvgPath, initialIngredient?.customSvgPath)
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (initialIngredient == null) "Nuevo ingrediente" else "Editar ingrediente",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorMessage = null
                },
                label = { Text("Nombre") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "CATEGORÍA",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IngredientCategory.entries.forEach { cat ->
                        EditorialPillChip(
                            label = cat.displayNameEs,
                            selected = category == cat,
                            onClick = { category = cat },
                        )
                    }
                }
            }

            if (onImportSvg != null) {
                HairlineDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IngredientIcon(
                        category = category,
                        customSvgPath = customSvgPath,
                        imageLoader = imageLoader,
                        size = 48.dp,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ilustración vectorial",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = if (customSvgPath != null) "SVG personalizado activo" else "Icono minimalista por defecto",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        onClick = { svgPicker.launch(arrayOf("image/svg+xml", "text/xml", "*/*")) },
                    ) {
                        Text("Elegir SVG")
                    }
                    if (customSvgPath != null) {
                        TextButton(
                            onClick = {
                                onDiscardUnsavedSvg?.invoke(customSvgPath, initialIngredient?.customSvgPath)
                                customSvgPath = null
                            },
                        ) {
                            Text("Restaurar")
                        }
                    }
                }
            }

            HairlineDivider()

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "NUTRICIÓN POR 100 G / 100 ML",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DecimalField(
                        value = kcalText,
                        onValueChange = { kcalText = it },
                        label = "Kcal",
                        modifier = Modifier.weight(1f),
                    )
                    DecimalField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = "Proteínas (g)",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DecimalField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = "Carbohidratos (g)",
                        modifier = Modifier.weight(1f),
                    )
                    DecimalField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = "Grasas (g)",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                    Text(
                        text = "Básico de despensa",
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = "Se incluirá automáticamente al buscar recetas por ingredientes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = isPantryBasic,
                    onCheckedChange = { isPantryBasic = it },
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = RecetAppThemeTokens.extraColors.accentWarm,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (initialIngredient != null && onDelete != null) {
                    OutlinedButton(
                        onClick = {
                            onDelete(initialIngredient) { err ->
                                if (err != null) {
                                    errorMessage = err
                                } else {
                                    onDismiss()
                                }
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = RecetAppThemeTokens.extraColors.accentWarm,
                        ),
                    ) {
                        Text("Eliminar")
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                Button(
                    onClick = {
                        isSaving = true
                        onSave(
                            initialIngredient?.id,
                            name,
                            category,
                            customSvgPath,
                            kcalText.toDoubleOrNull() ?: 0.0,
                            proteinText.toDoubleOrNull() ?: 0.0,
                            carbsText.toDoubleOrNull() ?: 0.0,
                            fatText.toDoubleOrNull() ?: 0.0,
                            isPantryBasic,
                        ) { err ->
                            isSaving = false
                            if (err != null) {
                                errorMessage = err
                            } else {
                                onDismiss()
                            }
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(24.dp),
                ) {
                    Text("Guardar")
                }
            }
        }
    }
}

@Composable
private fun DecimalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val sanitized = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
            onValueChange(sanitized)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    )
}

private fun formatNum(value: Double?): String {
    if (value == null || value == 0.0) return "0"
    return if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
}
