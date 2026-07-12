package com.lszczepanski.filamentstock

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform