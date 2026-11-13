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
import com.lszczepanski.filamentstock.filament.Color
import com.lszczepanski.filamentstock.filament.FilamentColor
import com.lszczepanski.filamentstock.filament.Filament
import com.lszczepanski.filamentstock.filament.FilamentMaterial
import com.lszczepanski.filamentstock.filament.Material
import com.lszczepanski.filamentstock.filament.NewFilament
import com.lszczepanski.filamentstock.filament.createFilamentRepository
import com.lszczepanski.filamentstock.filament.createSettingsRepository
import com.lszczepanski.filamentstock.filament.getFilamentDatabase
import kotlinx.coroutines.launch

@Composable
@Preview
fun App(platformContext: Any? = null) {
    val repository = remember(platformContext) {
        createFilamentRepository(platformContext)
    }
    val settingsRepository = remember {
        createSettingsRepository(getFilamentDatabase())
    }
    val filaments by repository.observeFilaments().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var activeDialog by remember { mutableStateOf<FilamentDialogState?>(null) }
    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
    var sortOrder by remember { mutableStateOf(SortOrder.NEWEST) }
    var materialFilter by remember { mutableStateOf<FilamentMaterial?>(null) }
    var brandFilter by remember { mutableStateOf<String?>(null) }

    MaterialTheme {
        Scaffold(
            modifier = Modifier.safeDrawingPadding(),
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (currentScreen != AppScreen.Main) {
                            TextButton(onClick = { currentScreen = AppScreen.Main }) {
                                Text("← Back")
                            }
                        }
                        Text(
                            text = when (currentScreen) {
                                AppScreen.Main -> "Filament Stock"
                                AppScreen.Settings -> "Settings"
                            },
                            style = MaterialTheme.typography.headlineSmall,
                        )
                    }
                    if (currentScreen == AppScreen.Main) {
                        TextButton(onClick = { currentScreen = AppScreen.Settings }) {
                            Text("Settings")
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentScreen == AppScreen.Main) {
                    FloatingActionButton(onClick = { activeDialog = FilamentDialogState.create() }) {
                        Text("+")
                    }
                }
            },
        ) { contentPadding ->
            when (currentScreen) {
                AppScreen.Main -> {
                    if (filaments.isEmpty()) {
                        EmptyFilamentState(contentPadding)
                    } else {
                        val visibleFilaments = remember(filaments, sortOrder, materialFilter, brandFilter) {
                            val filtered = filaments.filter { filament ->
                                (materialFilter == null || filament.material == materialFilter) &&
                                    (brandFilter == null || filament.brand == brandFilter)
                            }
                            when (sortOrder) {
                                SortOrder.NEWEST -> filtered
                                SortOrder.AMOUNT_ASC -> filtered.sortedBy { it.gramsRemaining }
                                SortOrder.AMOUNT_DESC -> filtered.sortedByDescending { it.gramsRemaining }
                            }
                        }
                        Column(modifier = Modifier.fillMaxSize().padding(contentPadding)) {
                            FilterSortBar(
                                brands = filaments.map { it.brand }.distinct().sorted(),
                                sortOrder = sortOrder,
                                onSortOrderChange = { sortOrder = it },
                                materialFilter = materialFilter,
                                onMaterialFilterChange = { materialFilter = it },
                                brandFilter = brandFilter,
                                onBrandFilterChange = { brandFilter = it },
                            )
                            if (visibleFilaments.isEmpty()) {
                                Box(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "No filaments match the selected filters.",
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                            } else {
                                FilamentList(
                                    modifier = Modifier.weight(1f),
                                    filaments = visibleFilaments,
                                    onEdit = { filament -> activeDialog = FilamentDialogState.edit(filament) },
                                )
                            }
                        }
                    }
                }
                AppScreen.Settings -> {
                    SettingsScreen(
                        paddingValues = contentPadding,
                        settingsRepository = settingsRepository,
                    )
                }
            }
        }

        activeDialog?.let { dialog ->
            FilamentFormDialog(
                state = dialog,
                settingsRepository = settingsRepository,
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

private enum class SortOrder(val label: String) {
    NEWEST("Newest first"),
    AMOUNT_ASC("Amount: low to high"),
    AMOUNT_DESC("Amount: high to low"),
}

private enum class AppScreen {
    Main,
    Settings,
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
private fun <T> FilterDropdown(
    modifier: Modifier,
    title: String,
    selectedLabel: String,
    options: List<Pair<String, T>>,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("$title: $selectedLabel", maxLines = 1)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { (label, value) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        onSelect(value)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun FilterSortBar(
    brands: List<String>,
    sortOrder: SortOrder,
    onSortOrderChange: (SortOrder) -> Unit,
    materialFilter: FilamentMaterial?,
    onMaterialFilterChange: (FilamentMaterial?) -> Unit,
    brandFilter: String?,
    onBrandFilterChange: (String?) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        FilterDropdown(
            modifier = Modifier.fillMaxWidth(),
            title = "Sort",
            selectedLabel = sortOrder.label,
            options = SortOrder.entries.map { it.label to it },
            onSelect = onSortOrderChange,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterDropdown(
                modifier = Modifier.weight(1f),
                title = "Material",
                selectedLabel = materialFilter?.label ?: "All",
                options = listOf<Pair<String, FilamentMaterial?>>("All" to null) +
                    FilamentMaterial.entries.map { it.label to it },
                onSelect = onMaterialFilterChange,
            )
            FilterDropdown(
                modifier = Modifier.weight(1f),
                title = "Manufacturer",
                selectedLabel = brandFilter ?: "All",
                options = listOf<Pair<String, String?>>("All" to null) + brands.map { it to it },
                onSelect = onBrandFilterChange,
            )
        }
    }
}

@Composable
private fun FilamentList(
    modifier: Modifier,
    filaments: List<Filament>,
    onEdit: (Filament) -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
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
                    if (filament.gramsRemaining == 0) {
                        Text(
                            text = "Out of stock",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Text(
                            text = "Remaining: ${filament.gramsRemaining} g",
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilamentFormDialog(
    state: FilamentDialogState,
    settingsRepository: com.lszczepanski.filamentstock.filament.SettingsRepository,
    onDismiss: () -> Unit,
    onSubmit: (NewFilament) -> Unit,
) {
    val initial = state.filament
    val materials by settingsRepository.observeMaterials().collectAsState(initial = emptyList())
    val manufacturers by settingsRepository.observeManufacturers().collectAsState(initial = emptyList())
    
    var brand by remember(initial?.id) { mutableStateOf(initial?.brand.orEmpty()) }
    var gramsText by remember(initial?.id) { mutableStateOf(initial?.gramsRemaining?.toString().orEmpty()) }
    var selectedMaterial by remember(initial?.id) { mutableStateOf(initial?.material ?: FilamentMaterial.PLA) }
    var selectedColor by remember(initial?.id) { mutableStateOf(initial?.color ?: FilamentColor.BLACK) }
    var showValidation by remember(initial?.id) { mutableStateOf(false) }
    var materialExpanded by remember { mutableStateOf(false) }
    var colorExpanded by remember { mutableStateOf(false) }
    var brandExpanded by remember { mutableStateOf(false) }

    val parsedGrams = gramsText.toIntOrNull()
    val isValid = brand.isNotBlank() && parsedGrams != null && parsedGrams >= 0
    val showGramsError = showValidation && (parsedGrams == null || parsedGrams < 0)
    val showBrandError = showValidation && brand.isBlank()
    val brandOptions = (manufacturers.map { it.name } + listOfNotNull(initial?.brand)).distinct()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add filament" else "Edit filament") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { brandExpanded = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (brand.isBlank()) "Manufacturer: select" else "Manufacturer: $brand")
                    }
                    DropdownMenu(
                        expanded = brandExpanded,
                        onDismissRequest = { brandExpanded = false },
                    ) {
                        if (brandOptions.isEmpty()) {
                            DropdownMenuItem(
                                text = { Text("Add manufacturers in Settings") },
                                onClick = { brandExpanded = false },
                            )
                        }
                        brandOptions.forEach { name ->
                            DropdownMenuItem(
                                text = { Text(name) },
                                onClick = {
                                    brand = name
                                    brandExpanded = false
                                },
                            )
                        }
                    }
                }
                if (showBrandError) {
                    Text(
                        text = "Select a manufacturer (add one in Settings).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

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
                            Text("Enter a whole number (0 or more).")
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

@Composable
private fun SettingsScreen(
    paddingValues: PaddingValues,
    settingsRepository: com.lszczepanski.filamentstock.filament.SettingsRepository,
) {
    val materials by settingsRepository.observeMaterials().collectAsState(initial = emptyList())
    val colors by settingsRepository.observeColors().collectAsState(initial = emptyList())
    val manufacturers by settingsRepository.observeManufacturers().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    
    var showAddMaterialDialog by remember { mutableStateOf(false) }
    var showAddColorDialog by remember { mutableStateOf(false) }
    var showAddManufacturerDialog by remember { mutableStateOf(false) }
    var addError by remember { mutableStateOf<String?>(null) }
    var deleteError by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Text(
                text = "Materials",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        item {
            OutlinedButton(
                onClick = { showAddMaterialDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Material")
            }
        }

        items(items = materials, key = { "material_${it.id}" }) { material ->
            MaterialItemRow(
                material = material,
                onDelete = {
                    scope.launch {
                        val success = settingsRepository.removeMaterial(material.id)
                        if (!success) {
                            deleteError = "Cannot delete '${material.name}' - it is in use by existing filaments."
                        }
                    }
                },
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        }

        item {
            Text(
                text = "Manufacturers",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        item {
            OutlinedButton(
                onClick = { showAddManufacturerDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Manufacturer")
            }
        }

        items(items = manufacturers, key = { "manufacturer_${it.id}" }) { manufacturer ->
            NameItemRow(
                name = manufacturer.name,
                onDelete = {
                    scope.launch {
                        val success = settingsRepository.removeManufacturer(manufacturer.id)
                        if (!success) {
                            deleteError = "Cannot delete '${manufacturer.name}' - it is in use by existing filaments."
                        }
                    }
                },
            )
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
        }

        item {
            Text(
                text = "Colors",
                style = MaterialTheme.typography.titleLarge,
            )
        }

        item {
            OutlinedButton(
                onClick = { showAddColorDialog = true },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Color")
            }
        }

        items(items = colors, key = { "color_${it.id}" }) { color ->
            ColorItemRow(
                color = color,
                onDelete = {
                    scope.launch {
                        val success = settingsRepository.removeColor(color.id)
                        if (!success) {
                            deleteError = "Cannot delete '${color.name}' - it is in use by existing filaments."
                        }
                    }
                },
            )
        }
    }

    if (showAddMaterialDialog) {
        AddMaterialDialog(
            onDismiss = { 
                showAddMaterialDialog = false
                addError = null
            },
            onAdd = { name ->
                scope.launch {
                    val success = settingsRepository.addMaterial(name)
                    if (success) {
                        showAddMaterialDialog = false
                        addError = null
                    } else {
                        addError = "Material already exists or name is empty."
                    }
                }
            },
            errorMessage = addError,
        )
    }

    if (showAddManufacturerDialog) {
        AddNameDialog(
            title = "Add Manufacturer",
            label = "Manufacturer Name",
            onDismiss = {
                showAddManufacturerDialog = false
                addError = null
            },
            onAdd = { name ->
                scope.launch {
                    val success = settingsRepository.addManufacturer(name)
                    if (success) {
                        showAddManufacturerDialog = false
                        addError = null
                    } else {
                        addError = "Manufacturer already exists or name is empty."
                    }
                }
            },
            errorMessage = addError,
        )
    }

    if (showAddColorDialog) {
        AddColorDialog(
            onDismiss = { 
                showAddColorDialog = false
                addError = null
            },
            onAdd = { name ->
                scope.launch {
                    val success = settingsRepository.addColor(name)
                    if (success) {
                        showAddColorDialog = false
                        addError = null
                    } else {
                        addError = "Color already exists or name is empty."
                    }
                }
            },
            errorMessage = addError,
        )
    }

    deleteError?.let { error ->
        AlertDialog(
            onDismissRequest = { deleteError = null },
            title = { Text("Cannot Delete") },
            text = { Text(error) },
            confirmButton = {
                TextButton(onClick = { deleteError = null }) {
                    Text("OK")
                }
            },
        )
    }
}

@Composable
private fun NameItemRow(
    name: String,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onDelete) {
            Text("Delete", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun AddNameDialog(
    title: String,
    label: String,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    errorMessage: String?,
) {
    var name by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                singleLine = true,
                label = { Text(label) },
                modifier = Modifier.fillMaxWidth(),
                isError = errorMessage != null,
                supportingText = {
                    if (errorMessage != null) {
                        Text(errorMessage)
                    }
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(name) },
                enabled = name.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun MaterialItemRow(
    material: Material,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = material.name,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onDelete) {
            Text("Delete", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun ColorItemRow(
    color: Color,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = color.name,
            style = MaterialTheme.typography.bodyMedium,
        )
        TextButton(onClick = onDelete) {
            Text("Delete", color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun AddMaterialDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    errorMessage: String?,
) {
    var materialName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Material") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = materialName,
                    onValueChange = { materialName = it },
                    singleLine = true,
                    label = { Text("Material Name") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(errorMessage)
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(materialName) },
                enabled = materialName.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@Composable
private fun AddColorDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
    errorMessage: String?,
) {
    var colorName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Color") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = colorName,
                    onValueChange = { colorName = it },
                    singleLine = true,
                    label = { Text("Color Name") },
                    modifier = Modifier.fillMaxWidth(),
                    isError = errorMessage != null,
                    supportingText = {
                        if (errorMessage != null) {
                            Text(errorMessage)
                        }
                    },
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onAdd(colorName) },
                enabled = colorName.isNotBlank(),
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}