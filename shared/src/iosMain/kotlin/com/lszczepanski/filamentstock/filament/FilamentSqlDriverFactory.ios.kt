package com.lszczepanski.filamentstock.filament

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.lszczepanski.filamentstock.filament.db.FilamentDatabase

actual fun createFilamentSqlDriver(platformContext: Any?): SqlDriver =
    NativeSqliteDriver(
        schema = FilamentDatabase.Schema,
        name = "filament_stock.db",
    )
