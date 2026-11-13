package com.lszczepanski.filamentstock.filament

import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeMaterials(): Flow<List<Material>>
    fun observeColors(): Flow<List<Color>>
    fun observeManufacturers(): Flow<List<Manufacturer>>
    suspend fun addManufacturer(name: String): Boolean
    suspend fun removeManufacturer(id: Long): Boolean
    suspend fun addMaterial(name: String): Boolean
    suspend fun removeMaterial(id: Long): Boolean
    suspend fun addColor(name: String): Boolean
    suspend fun removeColor(id: Long): Boolean
}
