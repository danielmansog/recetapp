package com.recetapp.ui.backup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.recetapp.data.json.RecipeJsonSerializer
import com.recetapp.ui.components.EditorialCard
import com.recetapp.ui.theme.RecetAppThemeTokens
import com.recetapp.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun BackupScreen(
    viewModel: BackupViewModel,
    onOpenRecipe: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val openJsonFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importFromUri(context.contentResolver, uri)
        }
    }

    val createBackupFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportFullBackupToUri(context.contentResolver, uri)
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Column {
                    Text(
                        text = "Importar y Backup",
                        style = MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "100% local. Importa recetas generadas por IA o guarda tu copia en JSON.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (state.statusMessage != null) {
                item {
                    EditorialCard(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentPadding = 14.dp,
                    ) {
                        Text(
                            text = state.statusMessage!!,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        val importedId = state.lastImportedSingleRecipeId
                        if (importedId != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = { onOpenRecipe(importedId) },
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text("Abrir receta importada →")
                            }
                        }
                    }
                }
            }

            if (state.errorMessage != null) {
                item {
                    EditorialCard(
                        containerColor = RecetAppThemeTokens.extraColors.fatContainer,
                        contentPadding = 14.dp,
                    ) {
                        Text(
                            text = state.errorMessage!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = RecetAppThemeTokens.extraColors.fatContent,
                        )
                    }
                }
            }

            item {
                EditorialCard(contentPadding = 18.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Recetas con IA (JSON)",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "Esquema oficial v1",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Copia el prompt, pídele una receta a tu IA y pega aquí el JSON resultante.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    FilledTonalButton(
                        onClick = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(
                                ClipData.newPlainText("Prompt RecetApp IA", RecipeJsonSerializer.AI_PROMPT_TEMPLATE),
                            )
                            scope.launch {
                                snackbarHostState.showSnackbar("Prompt para IA copiado al portapapeles.")
                            }
                        },
                        shape = RoundedCornerShape(24.dp),
                    ) {
                        Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Copiar prompt para IA")
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedTextField(
                        value = state.jsonInput,
                        onValueChange = viewModel::onJsonInputChange,
                        label = { Text("Pega aquí el JSON de la receta o backup") },
                        minLines = 5,
                        maxLines = 9,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilledTonalButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clipText = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
                                if (!clipText.isNullOrBlank()) {
                                    viewModel.onJsonInputChange(clipText)
                                } else {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("El portapapeles está vacío.")
                                    }
                                }
                            },
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Icon(Icons.Outlined.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Pegar")
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = viewModel::importFromInput,
                            enabled = !state.isBusy && state.jsonInput.isNotBlank(),
                            shape = RoundedCornerShape(24.dp),
                        ) {
                            Text(if (state.isBusy) "Importando…" else "Importar JSON")
                        }
                    }
                }
            }

            item {
                EditorialCard(contentPadding = 18.dp) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(RecetAppThemeTokens.extraColors.carbsContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = RecetAppThemeTokens.extraColors.carbsContent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Copia de seguridad local",
                                style = MaterialTheme.typography.titleLarge,
                            )
                            Text(
                                text = "${state.recipesCount} recetas · ${state.ingredientsCount} ingredientes en el dispositivo",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { createBackupFile.launch("recetapp_backup.json") },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Exportar")
                        }
                        FilledTonalButton(
                            onClick = { openJsonFile.launch(arrayOf("application/json", "text/plain", "*/*")) },
                            enabled = !state.isBusy,
                            shape = RoundedCornerShape(24.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(6.dp))
                            Text("Importar .json")
                        }
                    }
                }
            }
        }
    }
}
