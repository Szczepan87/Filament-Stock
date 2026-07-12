package com.lszczepanski.filamentstock.filament

import app.cash.sqldelight.db.SqlDriver

expect fun createFilamentSqlDriver(platformContext: Any? = null): SqlDriver
