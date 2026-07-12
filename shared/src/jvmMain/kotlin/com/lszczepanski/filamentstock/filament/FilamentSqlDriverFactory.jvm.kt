package com.lszczepanski.filamentstock.filament

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lszczepanski.filamentstock.filament.db.FilamentDatabase
import java.io.File

actual fun createFilamentSqlDriver(platformContext: Any?): SqlDriver {
    val databaseFile = File(System.getProperty("user.home"), ".filamentstock/filament_stock.db")
    databaseFile.parentFile?.mkdirs()
    return JdbcSqliteDriver(
        url = "jdbc:sqlite:${databaseFile.absolutePath}",
        schema = FilamentDatabase.Schema,
        migrateEmptySchema = true,
    )
}
