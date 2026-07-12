package com.lszczepanski.filamentstock

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.lszczepanski.filamentstock.filament.FilamentColor
import com.lszczepanski.filamentstock.filament.Filament
import com.lszczepanski.filamentstock.filament.FilamentMaterial
import com.lszczepanski.filamentstock.filament.NewFilament
import com.lszczepanski.filamentstock.filament.createFilamentRepository
import kotlinx.coroutines.launch

@Composable
@Preview
fun App(platformContext: Any? = null) {
    val repository = remember(platformContext) {
        createFilamentRepository(platformContext)
    }
    val filaments by repository.observeFilaments().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var activeDialog by remember { mutableStateOf<FilamentDialogState?>(null) }

    MaterialTheme {
        Scaffold(
            modifier = Modifier.safeDrawingPadding(),
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = "Filament Stock",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            },
            floatingActionButton = {
                FloatingActionButton(onClick = { activeDialog = FilamentDialogState.create() }) {
                    Text("+")
                }
            },
        ) { contentPadding ->
            if (filaments.isEmpty()) {
                EmptyFilamentState(contentPadding)
            } else {
                FilamentList(
                    paddingValues = contentPadding,
                    filaments = filaments,
                    onEdit = { filament -> activeDialog = FilamentDialogState.edit(filament) },
                )
            }
        }

        activeDialog?.let { dialog ->
            FilamentFormDialog(
                state = dialog,
                onDismiss = { activeDialog = null },
                onSubmit = { newFilament ->
                    scope.launch {
                        if (dialog.filament == null) {
                            repository.addFilament(newFilament)
                        } else {
                            repository.updateFilament(dialog.filament.id, newFilament)
                        }
                        activeDialog = null
                    }
                },
            )
        }
    }
}

private data class FilamentDialogState(
    val filament: Filament?,
) {
    companion object {
        fun create() = FilamentDialogState(filament = null)
        fun edit(filament: Filament) = FilamentDialogState(filament = filament)
    }
}

@Composable
private fun EmptyFilamentState(paddingValues: PaddingValues) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "No filaments yet.\nTap + to add your first spool.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun FilamentList(
    paddingValues: PaddingValues,
    filaments: List<Filament>,
    onEdit: (Filament) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(items = filaments, key = { it.id }) { filament ->
            Card(onClick = { onEdit(filament) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = filament.brand,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Material: ${filament.material.label}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "Color: ${filament.color.label}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = "Remaining: ${filament.gramsRemaining} g",
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun FilamentFormDialog(
    state: FilamentDialogState,
    onDismiss: () -> Unit,
    onSubmit: (NewFilament) -> Unit,
) {
    val initial = state.filament
    var brand by remember(initial?.id) { mutableStateOf(initial?.brand.orEmpty()) }
    var gramsText by remember(initial?.id) { mutableStateOf(initial?.gramsRemaining?.toString().orEmpty()) }
    var selectedMaterial by remember(initial?.id) { mutableStateOf(initial?.material ?: FilamentMaterial.PLA) }
    var selectedColor by remember(initial?.id) { mutableStateOf(initial?.color ?: FilamentColor.BLACK) }
    var showValidation by remember(initial?.id) { mutableStateOf(false) }
    var materialExpanded by remember { mutableStateOf(false) }
    var colorExpanded by remember { mutableStateOf(false) }

    val parsedGrams = gramsText.toIntOrNull()
    val isValid = brand.isNotBlank() && parsedGrams != null && parsedGrams > 0
    val showGramsError = showValidation && (parsedGrams == null || parsedGrams <= 0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add filament" else "Edit filament") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    singleLine = true,
                    label = { Text("Brand") },
                    modifier = Modifier.fillMaxWidth(),
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { materialExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Material: ${selectedMaterial.label}")
                    }
                    DropdownMenu(
                        expanded = materialExpanded,
                        onDismissRequest = { materialExpanded = false },
                    ) {
                        FilamentMaterial.entries.forEach { material ->
                            DropdownMenuItem(
                                text = { Text(material.label) },
                                onClick = {
                                    selectedMaterial = material
                                    materialExpanded = false
                                },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { colorExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Color: ${selectedColor.label}")
                    }
                    DropdownMenu(
                        expanded = colorExpanded,
                        onDismissRequest = { colorExpanded = false },
                    ) {
                        FilamentColor.entries.forEach { color ->
                            DropdownMenuItem(
                                text = { Text(color.label) },
                                onClick = {
                                    selectedColor = color
                                    colorExpanded = false
                                },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = gramsText,
                    onValueChange = { gramsText = it.filter(Char::isDigit) },
                    singleLine = true,
                    label = { Text("Amount (grams)") },
                    isError = showGramsError,
                    supportingText = {
                        if (showGramsError) {
                            Text("Enter a whole number greater than 0.")
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (!isValid || parsedGrams == null) {
                        showValidation = true
                        return@TextButton
                    }
                    onSubmit(
                        NewFilament(
                            brand = brand.trim(),
                            material = selectedMaterial,
                            color = selectedColor,
                            gramsRemaining = parsedGrams,
                        ),
                    )
                },
            ) {
                Text(if (initial == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )

    LaunchedEffect(brand, gramsText) {
        if (showValidation && isValid) {
            showValidation = false
        }
    }
}