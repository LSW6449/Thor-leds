package io.github.thorleds

import kotlin.math.pow

/** Couleur de l'interface, tirée de l'effet en cours et toujours assez claire pour rester lisible. */
object Accents {
    const val DEFAULT = 0x7CE7E1
    private const val MIN_LUMINANCE = 0.34

    fun of(config: LedConfig): Int {
        val candidates = when {
            config.effect == Effect.FIRE -> listOf(0xFF7A1A)
            config.effect == Effect.STORM -> listOf(0x6F8CFF)
            config.effect == Effect.OCEAN -> listOf(0x20A0FF)
            config.effect == Effect.SUNSET -> listOf(0xFF6A30)
            config.effect == Effect.FOREST -> listOf(0x60E040)
            config.effect == Effect.CHRISTMAS -> listOf(0xFF3030)
            config.effect == Effect.HALLOWEEN -> listOf(0xFF7A1A)
            config.effect == Effect.LIGHTHOUSE -> listOf(0xFFE080)
            config.effect == Effect.SNOW -> listOf(0x88C4FF)
            config.effect == Effect.AQUARIUM -> listOf(0x20D0E0)
            config.effect == Effect.GOLD || config.effect == Effect.GOBBLER -> listOf(0xFFC840)
            config.effect == Effect.HOLOGRAM -> listOf(0x30E0FF)
            config.effect == Effect.CANDY -> listOf(0xFF4050)
            config.effect == Effect.TRAFFIC || config.effect == Effect.PILOT -> listOf(0x30E060)
            config.effect == Effect.TOXIC -> listOf(0x90FF20)
            config.effect == Effect.MATRIX -> listOf(0x30FF60)
            config.effect == Effect.CUSTOM -> config.custom?.steps.orEmpty().flatMap { it.leds }
            config.effect.kind == Kind.ZONES -> config.zones.leds
            config.effect.usesPalette -> config.palette
            else -> return DEFAULT
        }
        return readable(candidates.firstOrNull { spread(it) > 90 } ?: return DEFAULT)
    }

    private fun readable(color: Int): Int {
        var result = color
        var step = 0
        while (luminance(result) < MIN_LUMINANCE) result = Effects.blend(color, 0xFFFFFF, ++step * 0.05f)
        return result
    }

    /** Écart entre les composantes : faible pour un gris, un blanc ou un noir. */
    private fun spread(color: Int): Int {
        val channels = listOf(color shr 16 and 0xFF, color shr 8 and 0xFF, color and 0xFF)
        return channels.max() - channels.min()
    }

    /** Luminance relative selon WCAG, de 0 à 1. */
    fun luminance(color: Int): Double {
        fun linear(shift: Int): Double {
            val c = (color shr shift and 0xFF) / 255.0
            return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
    }
}
