package com.lszczepanski.filamentstock.filament

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.lszczepanski.filamentstock.filament.db.FilamentDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

fun createSettingsRepository(database: FilamentDatabase): SettingsRepository {
    return SqlDelightSettingsRepository(database)
}

class SqlDelightSettingsRepository(
    private val database: FilamentDatabase,
) : SettingsRepository {

    override fun observeMaterials(): Flow<List<Material>> =
        database.materialQueries
            .selectAll()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    Material(
                        id = row.id,
                        name = row.name,
                    )
                }
            }

    override fun observeColors(): Flow<List<Color>> =
        database.colorQueries
            .selectAll()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    Color(
                        id = row.id,
                        name = row.name,
                    )
                }
            }

    override fun observeManufacturers(): Flow<List<Manufacturer>> =
        database.manufacturerQueries
            .selectAll()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    Manufacturer(
                        id = row.id,
                        name = row.name,
                    )
                }
            }

    override suspend fun addManufacturer(name: String): Boolean = withContext(Dispatchers.Default) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return@withContext false

        val exists = database.manufacturerQueries.countByName(trimmedName).executeAsOne() > 0L
        if (exists) return@withContext false

        database.manufacturerQueries.insertManufacturer(
            name = trimmedName,
            created_at_epoch_millis = currentTimeMillis(),
        )
        true
    }

    override suspend fun removeManufacturer(id: Long): Boolean = withContext(Dispatchers.Default) {
        val manufacturer = database.manufacturerQueries.selectById(id).executeAsOneOrNull()
            ?: return@withContext false

        val usageCount = database.filamentQueries.countByBrand(manufacturer.name).executeAsOne()
        if (usageCount > 0L) return@withContext false

        database.manufacturerQueries.deleteManufacturer(id)
        true
    }

    override suspend fun addMaterial(name: String): Boolean = withContext(Dispatchers.Default) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return@withContext false

        val exists = database.materialQueries.countByName(trimmedName).executeAsOne() > 0L
        if (exists) return@withContext false

        database.materialQueries.insertMaterial(
            name = trimmedName,
            created_at_epoch_millis = currentTimeMillis(),
        )
        true
    }

    override suspend fun removeMaterial(id: Long): Boolean = withContext(Dispatchers.Default) {
        val material = database.materialQueries.selectById(id).executeAsOneOrNull()
            ?: return@withContext false

        val usageCount = database.filamentQueries.countByMaterial(material.name).executeAsOne()
        if (usageCount > 0L) return@withContext false

        database.materialQueries.deleteMaterial(id)
        true
    }

    override suspend fun addColor(name: String): Boolean = withContext(Dispatchers.Default) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return@withContext false

        val exists = database.colorQueries.countByName(trimmedName).executeAsOne() > 0L
        if (exists) return@withContext false

        database.colorQueries.insertColor(
            name = trimmedName,
            created_at_epoch_millis = currentTimeMillis(),
        )
        true
    }

    override suspend fun removeColor(id: Long): Boolean = withContext(Dispatchers.Default) {
        val color = database.colorQueries.selectById(id).executeAsOneOrNull()
            ?: return@withContext false

        val usageCount = database.filamentQueries.countByColor(color.name).executeAsOne()
        if (usageCount > 0L) return@withContext false

        database.colorQueries.deleteColor(id)
        true
    }
}
