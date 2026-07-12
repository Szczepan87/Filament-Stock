package com.lszczepanski.filamentstock.filament

import kotlinx.coroutines.flow.Flow

interface FilamentRepository {
    fun observeFilaments(): Flow<List<Filament>>
    suspend fun addFilament(newFilament: NewFilament)
    suspend fun updateFilament(id: Long, newFilament: NewFilament)
}
