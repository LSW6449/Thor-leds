package io.github.thorleds

import kotlin.random.Random

/** Mode aléatoire : tire un effet et invente des couleurs qui vont ensemble. */
object Shuffle {
    /** Durées proposées, en secondes. */
    val INTERVALS = listOf(10 to "10 s", 30 to "30 s", 60 to "1 min", 300 to "5 min")
    const val DEFAULT_SECONDS = 30

    /**
     * Effets qui utilisent les couleurs tirées. Ceux de la manette, éteints tant qu'on n'appuie pas,
     * et ceux qui ont leurs propres couleurs sont laissés de côté.
     */
    val POOL = Effect.entries.filter { it.kind == Kind.ZONES || it.kind == Kind.PALETTE || it.kind == Kind.GLOW }

    /**
     * Favoris utilisables au hasard, ceux de la manette compris puisqu'ils ont été choisis exprès.
     * « Écran » demande un accord à chaque fois, et « Éteint » n'a rien à montrer.
     */
    fun usable(favorites: List<Effect>) = favorites - setOf(Effect.SCREEN, Effect.OFF)

    /**
     * La luminosité, la vitesse et le choix des anneaux restent ceux de l'utilisateur, et ses [creations]
     * gardent leurs couleurs. Si [even], elles ont autant de chances que les effets ; sinon, comme il y a
     * bien plus d'effets, elles sont favorisées : 10 % par création, 25 % au plus.
     */
    fun next(
        current: LedConfig,
        random: Random = Random,
        pool: List<Effect> = POOL,
        creations: List<Creation> = emptyList(),
        even: Boolean = false,
    ): LedConfig {
        val effects = pool - current.effect
        val others = creations.filter { current.effect != Effect.CUSTOM || it.id != current.custom?.id }
        val chance = when {
            others.isEmpty() -> if (pool.isEmpty() && creations.isNotEmpty()) 1f else 0f
            effects.isEmpty() -> 1f
            even -> others.size.toFloat() / (others.size + effects.size)
            else -> minOf(0.25f, 0.1f * others.size)
        }
        if (random.nextFloat() < chance) {
            return current.copy(effect = Effect.CUSTOM, custom = others.ifEmpty { creations }.random(random))
        }
        val colors = palette(random)
        val shift = random.nextInt(2)
        return current.copy(
            // Avec un seul favori, seules les couleurs changent.
            effect = effects.ifEmpty { pool }.random(random),
            palette = colors,
            zones = Frame.build { side, p -> colors[(p + side * shift) % colors.size] },
            points = random.nextInt(2, Frame.RING + 1),
            motion = Motion.entries.random(random),
        )
    }

    /** 2 à 4 teintes : voisines, opposées ou réparties sur tout le cercle. */
    fun palette(random: Random): List<Int> {
        val count = random.nextInt(2, 5)
        val start = random.nextFloat() * 360
        val step = when (random.nextInt(3)) {
            0 -> 35f
            1 -> 150f
            else -> 360f / count
        }
        // Une palette sur trois est plus douce.
        val saturation = if (random.nextInt(3) == 0) 0.65f else 1f
        return List(count) { Effects.hsv((start + it * step) % 360, saturation, 1f) }
    }
}
