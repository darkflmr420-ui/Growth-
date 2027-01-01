package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Primary Light Aesthetic Editorial Palette (Linen Beige, Crisp Ivory White, Sage Green, Classy Brown)
val LinenCanvas = Color(0xFFF5F1E9)         // Warm linen beige background
val IvorySurface = Color(0xFFFFFDFA)        // Clean ivory white cards
val CreamSurfaceElevated = Color(0xFFECE6DA)// Soft oat / cream elevated surface
val SandSurfaceHigh = Color(0xFFE2D9C8)     // Warm sand chips & secondary containers
val StoneOutline = Color(0xFFD5CBB9)        // Subtle classy beige border
val StoneOutlineSubtle = Color(0xFFE6DED0)  // Delicate hairline divider

val SagePrimary = Color(0xFF56735C)         // Deep classy muted sage green (strong contrast)
val SagePrimaryContainer = Color(0xFFE0E9DF)// Pale sage mist container
val EspressoSecondary = Color(0xFF6E503B)   // Classy espresso / walnut brown
val EspressoContainer = Color(0xFFEEE3D9)   // Warm latte container
val ClayTertiary = Color(0xFFA97455)        // Soft terracotta / caramel accent
val ClayContainer = Color(0xFFF4E6DC)       // Pale blush clay container

val LightOnSurface = Color(0xFF2B231D)      // Deep warm espresso charcoal ink
val LightOnSurfaceMuted = Color(0xFF6D6055) // Warm taupe secondary text
val LightOnSurfaceSubtle = Color(0xFF948577)// Soft driftwood tertiary text

// Warm Espresso & Olive Dark Palette (Optional dark mode matching the classy aesthetic)
val EspressoCanvas = Color(0xFF191512)
val EspressoSurface = Color(0xFF231D19)
val EspressoSurfaceElevated = Color(0xFF2D2621)
val EspressoSurfaceHigh = Color(0xFF393029)
val EspressoOutline = Color(0xFF4B4036)
val EspressoOutlineSubtle = Color(0xFF362E27)

val SagePrimaryDark = Color(0xFF94B297)
val SageContainerDark = Color(0xFF28372B)
val SandSecondaryDark = Color(0xFFCBB298)
val SandContainerDark = Color(0xFF3E3024)
val ClayTertiaryDark = Color(0xFFD59B78)
val ClayContainerDark = Color(0xFF422C1F)

val DarkOnSurface = Color(0xFFF2ECE4)
val DarkOnSurfaceMuted = Color(0xFFB5A89B)
val DarkOnSurfaceSubtle = Color(0xFF84776B)

// Semantic Heatmap / Habit Status Colors (Classy Earthy Palette)
val StatusCompleted = Color(0xFF4F7B5A)     // Classy sage green: completed
val StatusHigh = Color(0xFF83A786)          // Soft meadow sage: high progress (75-99%)
val StatusModerate = Color(0xFFC99A4E)      // Warm ochre sand: moderate progress (40-74%)
val StatusLow = Color(0xFFC06C5A)           // Muted terracotta: low / incomplete
val StatusModified = Color(0xFF6B8191)      // Muted slate-sage blue: modified
val StatusSkippedDark = Color(0xFF4A4037)   // Warm taupe-brown for skipped/exempted
val StatusSkippedLight = Color(0xFFD1C7B8)  // Soft greige
val StatusEmptyDark = Color(0xFF28221D)     // No activity (dark)
val StatusEmptyLight = Color(0xFFECE5D8)    // Soft cream sand (light)
val StatusError = Color(0xFFB34D40)

// Classy Earthy Accent Colors (preserves legacy keys cleanly while upgrading hue harmony!)
val AccentSage = Color(0xFF56735C)
val AccentBrown = Color(0xFF6E503B)
val AccentClay = Color(0xFFA97455)
val AccentOlive = Color(0xFF7B855B)
val AccentSand = Color(0xFFB8955A)
val AccentSlate = Color(0xFF627584)
val AccentRosewood = Color(0xFFA86A6A)
val AccentMoss = Color(0xFF4E6F64)

fun resolveAccentColor(key: String): Color = when (key.lowercase()) {
    "sage", "cyan", "emerald", "green" -> AccentSage
    "brown", "espresso" -> AccentBrown
    "clay", "orange", "amber", "terracotta" -> AccentClay
    "olive", "lime" -> AccentOlive
    "sand", "gold" -> AccentSand
    "slate", "blue", "indigo" -> AccentSlate
    "rosewood", "rose", "pink" -> AccentRosewood
    "moss", "teal" -> AccentMoss
    else -> AccentSage
}

val PROFILE_ACCENT_OPTIONS = listOf(
    "sage" to "Sage",
    "brown" to "Brown",
    "clay" to "Clay",
    "moss" to "Moss",
    "olive" to "Olive",
    "sand" to "Sand",
    "slate" to "Slate",
    "rosewood" to "Rosewood"
)
