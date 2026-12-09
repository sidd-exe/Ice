package com.savagetomato.ice.ui.contests

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.abs

@Immutable
data class SpotlightPaletteTokens(
    val container: Color,
    val onContainer: Color,
    val onContainerMuted: Color,
    val border: Color,
    val accentBadge: Color,
    val onAccentBadge: Color,
    val chipContainer: Color,
    val onChipContainer: Color,
    val timerTileContainer: Color,
    val onTimerTile: Color,
    val primaryAction: Color,
    val onPrimaryAction: Color,
    val bellContainer: Color,
    val onBellContainer: Color,
    val bellActiveContainer: Color,
    val onBellActiveContainer: Color
)

@Immutable
data class SpotlightPalette(
    val id: String,
    val name: String,
    val hueDegrees: Float,
    val light: SpotlightPaletteTokens,
    val dark: SpotlightPaletteTokens
)

val SpotlightPalettes: List<SpotlightPalette> = listOf(
    SpotlightPalette(
        id = "electric_violet",
        name = "Electric Violet",
        hueDegrees = 264f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFECE2FF),
            onContainer = Color(0xFF20005E),
            onContainerMuted = Color(0xFF4C3A7A),
            border = Color(0xFF673AB7).copy(alpha = 0.30f),
            accentBadge = Color(0xFF5D34D6),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFDDD0FA),
            onChipContainer = Color(0xFF2A1463),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF34148B),
            primaryAction = Color(0xFF5D34D6),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFDDD0FA),
            onBellContainer = Color(0xFF2A1463),
            bellActiveContainer = Color(0xFF5D34D6),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF2B1C54),
            onContainer = Color(0xFFF2EAFF),
            onContainerMuted = Color(0xFFCEC0F5),
            border = Color(0xFFD0BCFF).copy(alpha = 0.34f),
            accentBadge = Color(0xFFD0BCFF),
            onAccentBadge = Color(0xFF2B0E66),
            chipContainer = Color(0xFF3E2C70),
            onChipContainer = Color(0xFFEDE4FF),
            timerTileContainer = Color(0xFF3B2A6B),
            onTimerTile = Color(0xFFF6F0FF),
            primaryAction = Color(0xFFD0BCFF),
            onPrimaryAction = Color(0xFF290C63),
            bellContainer = Color(0xFF3E2C70),
            onBellContainer = Color(0xFFEDE4FF),
            bellActiveContainer = Color(0xFFD0BCFF),
            onBellActiveContainer = Color(0xFF290C63)
        )
    ),
    SpotlightPalette(
        id = "sunset_coral",
        name = "Sunset Coral",
        hueDegrees = 14f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFFFDDD4),
            onContainer = Color(0xFF410900),
            onContainerMuted = Color(0xFF753427),
            border = Color(0xFFC73E22).copy(alpha = 0.30f),
            accentBadge = Color(0xFFC43A1E),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFFFC7B9),
            onChipContainer = Color(0xFF521305),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF8C1D09),
            primaryAction = Color(0xFFC43A1E),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFFFC7B9),
            onBellContainer = Color(0xFF521305),
            bellActiveContainer = Color(0xFFC43A1E),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF4C1D13),
            onContainer = Color(0xFFFFECE7),
            onContainerMuted = Color(0xFFFFC1B3),
            border = Color(0xFFFFB5A3).copy(alpha = 0.34f),
            accentBadge = Color(0xFFFFB5A3),
            onAccentBadge = Color(0xFF561204),
            chipContainer = Color(0xFF662A1D),
            onChipContainer = Color(0xFFFFE3DC),
            timerTileContainer = Color(0xFF5F261A),
            onTimerTile = Color(0xFFFFF1ED),
            primaryAction = Color(0xFFFFB5A3),
            onPrimaryAction = Color(0xFF561204),
            bellContainer = Color(0xFF662A1D),
            onBellContainer = Color(0xFFFFE3DC),
            bellActiveContainer = Color(0xFFFFB5A3),
            onBellActiveContainer = Color(0xFF561204)
        )
    ),
    SpotlightPalette(
        id = "warm_amber",
        name = "Warm Amber",
        hueDegrees = 36f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFFFE4B5),
            onContainer = Color(0xFF331900),
            onContainerMuted = Color(0xFF6B410F),
            border = Color(0xFFB56600).copy(alpha = 0.30f),
            accentBadge = Color(0xFFA65B00),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFFFD38C),
            onChipContainer = Color(0xFF402100),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF753D00),
            primaryAction = Color(0xFFA65B00),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFFFD38C),
            onBellContainer = Color(0xFF402100),
            bellActiveContainer = Color(0xFFA65B00),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF422905),
            onContainer = Color(0xFFFFF0D9),
            onContainerMuted = Color(0xFFFAD196),
            border = Color(0xFFFFC46B).copy(alpha = 0.34f),
            accentBadge = Color(0xFFFFC46B),
            onAccentBadge = Color(0xFF422400),
            chipContainer = Color(0xFF5B3A0B),
            onChipContainer = Color(0xFFFFE9C7),
            timerTileContainer = Color(0xFF543509),
            onTimerTile = Color(0xFFFFF5E5),
            primaryAction = Color(0xFFFFC46B),
            onPrimaryAction = Color(0xFF422400),
            bellContainer = Color(0xFF5B3A0B),
            onBellContainer = Color(0xFFFFE9C7),
            bellActiveContainer = Color(0xFFFFC46B),
            onBellActiveContainer = Color(0xFF422400)
        )
    ),
    SpotlightPalette(
        id = "vibrant_emerald",
        name = "Vibrant Emerald",
        hueDegrees = 152f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFC8F5DC),
            onContainer = Color(0xFF002112),
            onContainerMuted = Color(0xFF1D5239),
            border = Color(0xFF00794B).copy(alpha = 0.30f),
            accentBadge = Color(0xFF007346),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFAAE8C6),
            onChipContainer = Color(0xFF002C18),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF005533),
            primaryAction = Color(0xFF007346),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFAAE8C6),
            onBellContainer = Color(0xFF002C18),
            bellActiveContainer = Color(0xFF007346),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF0A3925),
            onContainer = Color(0xFFE0FFEF),
            onContainerMuted = Color(0xFF9EE4BE),
            border = Color(0xFF6FE6AA).copy(alpha = 0.34f),
            accentBadge = Color(0xFF6FE6AA),
            onAccentBadge = Color(0xFF003820),
            chipContainer = Color(0xFF135036),
            onChipContainer = Color(0xFFD2FBE4),
            timerTileContainer = Color(0xFF104830),
            onTimerTile = Color(0xFFECFFF5),
            primaryAction = Color(0xFF6FE6AA),
            onPrimaryAction = Color(0xFF003820),
            bellContainer = Color(0xFF135036),
            onBellContainer = Color(0xFFD2FBE4),
            bellActiveContainer = Color(0xFF6FE6AA),
            onBellActiveContainer = Color(0xFF003820)
        )
    ),
    SpotlightPalette(
        id = "crimson_rose",
        name = "Crimson Rose",
        hueDegrees = 342f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFFFD8E4),
            onContainer = Color(0xFF3E001A),
            onContainerMuted = Color(0xFF722B45),
            border = Color(0xFFB51B53).copy(alpha = 0.30f),
            accentBadge = Color(0xFFB31B52),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFFFBFD3),
            onChipContainer = Color(0xFF4F0524),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF8C0D3C),
            primaryAction = Color(0xFFB31B52),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFFFBFD3),
            onBellContainer = Color(0xFF4F0524),
            bellActiveContainer = Color(0xFFB31B52),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF4D132B),
            onContainer = Color(0xFFFFEAF1),
            onContainerMuted = Color(0xFFFFB5CE),
            border = Color(0xFFFFA9C7).copy(alpha = 0.34f),
            accentBadge = Color(0xFFFFA9C7),
            onAccentBadge = Color(0xFF570929),
            chipContainer = Color(0xFF681E3C),
            onChipContainer = Color(0xFFFFDFEB),
            timerTileContainer = Color(0xFF601936),
            onTimerTile = Color(0xFFFFF1F6),
            primaryAction = Color(0xFFFFA9C7),
            onPrimaryAction = Color(0xFF570929),
            bellContainer = Color(0xFF681E3C),
            onBellContainer = Color(0xFFFFDFEB),
            bellActiveContainer = Color(0xFFFFA9C7),
            onBellActiveContainer = Color(0xFF570929)
        )
    ),
    SpotlightPalette(
        id = "deep_magenta",
        name = "Deep Magenta",
        hueDegrees = 304f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFF9D8FF),
            onContainer = Color(0xFF350040),
            onContainerMuted = Color(0xFF662773),
            border = Color(0xFF9323A6).copy(alpha = 0.30f),
            accentBadge = Color(0xFF8B209E),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFEEBDFA),
            onChipContainer = Color(0xFF450752),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF6F1180),
            primaryAction = Color(0xFF8B209E),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFEEBDFA),
            onBellContainer = Color(0xFF450752),
            bellActiveContainer = Color(0xFF8B209E),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF45144D),
            onContainer = Color(0xFFFCEBFF),
            onContainerMuted = Color(0xFFEDB8F7),
            border = Color(0xFFF0ADFF).copy(alpha = 0.34f),
            accentBadge = Color(0xFFF0ADFF),
            onAccentBadge = Color(0xFF4C0859),
            chipContainer = Color(0xFF5D2068),
            onChipContainer = Color(0xFFF9E0FF),
            timerTileContainer = Color(0xFF551B5F),
            onTimerTile = Color(0xFFFDF2FF),
            primaryAction = Color(0xFFF0ADFF),
            onPrimaryAction = Color(0xFF4C0859),
            bellContainer = Color(0xFF5D2068),
            onBellContainer = Color(0xFFF9E0FF),
            bellActiveContainer = Color(0xFFF0ADFF),
            onBellActiveContainer = Color(0xFF4C0859)
        )
    ),
    SpotlightPalette(
        id = "cobalt_sapphire",
        name = "Cobalt Sapphire",
        hueDegrees = 224f,
        light = SpotlightPaletteTokens(
            container = Color(0xFFDCE5FF),
            onContainer = Color(0xFF00194A),
            onContainerMuted = Color(0xFF29427B),
            border = Color(0xFF2155CC).copy(alpha = 0.30f),
            accentBadge = Color(0xFF1E50C4),
            onAccentBadge = Color(0xFFFFFFFF),
            chipContainer = Color(0xFFC5D5FF),
            onChipContainer = Color(0xFF0A245C),
            timerTileContainer = Color(0xFFFFFFFF),
            onTimerTile = Color(0xFF143C9C),
            primaryAction = Color(0xFF1E50C4),
            onPrimaryAction = Color(0xFFFFFFFF),
            bellContainer = Color(0xFFC5D5FF),
            onBellContainer = Color(0xFF0A245C),
            bellActiveContainer = Color(0xFF1E50C4),
            onBellActiveContainer = Color(0xFFFFFFFF)
        ),
        dark = SpotlightPaletteTokens(
            container = Color(0xFF142A57),
            onContainer = Color(0xFFEAF0FF),
            onContainerMuted = Color(0xFFB5CAFF),
            border = Color(0xFFAEC6FF).copy(alpha = 0.34f),
            accentBadge = Color(0xFFAEC6FF),
            onAccentBadge = Color(0xFF082257),
            chipContainer = Color(0xFF213C75),
            onChipContainer = Color(0xFFDEE7FF),
            timerTileContainer = Color(0xFF1C3569),
            onTimerTile = Color(0xFFF2F5FF),
            primaryAction = Color(0xFFAEC6FF),
            onPrimaryAction = Color(0xFF082257),
            bellContainer = Color(0xFF213C75),
            onBellContainer = Color(0xFFDEE7FF),
            bellActiveContainer = Color(0xFFAEC6FF),
            onBellActiveContainer = Color(0xFF082257)
        )
    )
)

fun selectDistinctSpotlightPalette(
    activePrimary: Color,
    seed: Int
): SpotlightPalette {
    val (primaryHue, primarySat) = rgbToHueAndSat(activePrimary)

    val eligible = if (primarySat < 0.12f) {
        SpotlightPalettes
    } else {
        SpotlightPalettes.filter { palette ->
            circularHueDistance(palette.hueDegrees, primaryHue) >= 42f
        }.ifEmpty {
            listOf(SpotlightPalettes.maxBy { circularHueDistance(it.hueDegrees, primaryHue) })
        }
    }

    val index = ((seed % eligible.size) + eligible.size) % eligible.size
    return eligible[index]
}

private fun rgbToHueAndSat(color: Color): Pair<Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    val sat = if (max == 0f) 0f else delta / max
    if (delta == 0f) return 0f to 0f
    val rawHue = when (max) {
        r -> ((g - b) / delta) % 6f
        g -> ((b - r) / delta) + 2f
        else -> ((r - g) / delta) + 4f
    } * 60f
    val hue = if (rawHue < 0f) rawHue + 360f else rawHue
    return hue to sat
}

private fun circularHueDistance(a: Float, b: Float): Float {
    val diff = abs(a - b)
    return minOf(diff, 360f - diff)
}
