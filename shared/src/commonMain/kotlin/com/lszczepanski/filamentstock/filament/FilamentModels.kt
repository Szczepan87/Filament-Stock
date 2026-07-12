package com.lszczepanski.filamentstock.filament

data class Filament(
    val id: Long,
    val brand: String,
    val material: FilamentMaterial,
    val color: FilamentColor,
    val gramsRemaining: Int,
)

data class NewFilament(
    val brand: String,
    val material: FilamentMaterial,
    val color: FilamentColor,
    val gramsRemaining: Int,
)

enum class FilamentMaterial(val label: String) {
    PLA("PLA"),
    PETG("PETG"),
    ABS("ABS"),
    ASA("ASA"),
}

enum class FilamentColor(val label: String) {
    BLACK("Black"),
    WHITE("White"),
    GRAY("Gray"),
    RED("Red"),
    GREEN("Green"),
    BLUE("Blue"),
    YELLOW("Yellow"),
    ORANGE("Orange"),
    PURPLE("Purple"),
    PINK("Pink"),
    BROWN("Brown"),
    CYAN("Cyan"),
    MAGENTA("Magenta"),
    LIME("Lime"),
    TEAL("Teal"),
    SILVER("Silver"),
}
