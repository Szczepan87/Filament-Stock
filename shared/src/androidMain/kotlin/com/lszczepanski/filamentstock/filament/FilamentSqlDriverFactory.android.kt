package com.lszczepanski.filamentstock.filament

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.lszczepanski.filamentstock.filament.db.FilamentDatabase

actual fun createFilamentSqlDriver(platformContext: Any?): SqlDriver {
    val context = platformContext as? Context
        ?: error("Android context is required to create the SQLDelight driver.")
    return AndroidSqliteDriver(
        schema = FilamentDatabase.Schema,
        context = context,
        name = "filament_stock.db",
    )
}
