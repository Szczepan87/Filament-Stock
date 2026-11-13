package com.lszczepanski.filamentstock.filament

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.lszczepanski.filamentstock.filament.db.FilamentDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private var _filamentDatabase: FilamentDatabase? = null

fun createFilamentRepository(platformContext: Any? = null): FilamentRepository {
    val database = FilamentDatabase(driver = createFilamentSqlDriver(platformContext))
    _filamentDatabase = database
    
    // Initialize default materials and colors on first run
    initializeDefaultData(database)
    
    return SqlDelightFilamentRepository(database)
}

fun getFilamentDatabase(): FilamentDatabase {
    return _filamentDatabase ?: error("Filament database not initialized")
}

private fun initializeDefaultData(database: FilamentDatabase) {
    val defaultMaterials = listOf("PLA", "PETG", "ABS", "ASA")
    val defaultColors = listOf("Black", "White", "Gray", "Red", "Green", "Blue", "Yellow", "Orange", "Purple", "Pink", "Brown", "Cyan", "Magenta", "Lime", "Teal", "Silver")
    
    defaultMaterials.forEach { name ->
        val exists = database.materialQueries.countByName(name).executeAsOne() > 0L
        if (!exists) {
            database.materialQueries.insertMaterial(
                name = name,
                created_at_epoch_millis = currentTimeMillis(),
            )
        }
    }
    
    // Brands entered before manufacturers existed become manufacturers
    database.filamentQueries.selectDistinctBrands().executeAsList().forEach { brand ->
        val name = brand.trim()
        if (name.isNotEmpty() && database.manufacturerQueries.countByName(name).executeAsOne() == 0L) {
            database.manufacturerQueries.insertManufacturer(
                name = name,
                created_at_epoch_millis = currentTimeMillis(),
            )
        }
    }

    defaultColors.forEach { name ->
        val exists = database.colorQueries.countByName(name).executeAsOne() > 0L
        if (!exists) {
            database.colorQueries.insertColor(
                name = name,
                created_at_epoch_millis = currentTimeMillis(),
            )
        }
    }
}

class SqlDelightFilamentRepository(
    private val database: FilamentDatabase,
) : FilamentRepository {

    override fun observeFilaments(): Flow<List<Filament>> =
        database.filamentQueries
            .selectAll()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { rows ->
                rows.map { row ->
                    Filament(
                        id = row.id,
                        brand = row.brand,
                        material = FilamentMaterial.valueOf(row.material),
                        color = FilamentColor.valueOf(row.color),
                        gramsRemaining = row.grams_remaining.toInt(),
                    )
                }
            }

    override suspend fun addFilament(newFilament: NewFilament) {
        database.filamentQueries.insertFilament(
            brand = newFilament.brand,
            material = newFilament.material.name,
            color = newFilament.color.name,
            grams_remaining = newFilament.gramsRemaining.toLong(),
            created_at_epoch_millis = currentTimeMillis(),
        )
    }

    override suspend fun updateFilament(id: Long, newFilament: NewFilament) {
        database.filamentQueries.updateFilament(
            brand = newFilament.brand,
            material = newFilament.material.name,
            color = newFilament.color.name,
            grams_remaining = newFilament.gramsRemaining.toLong(),
            id = id,
        )
    }
}
