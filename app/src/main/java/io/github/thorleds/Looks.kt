package io.github.thorleds

/** Ambiances enregistrées : tous les réglages visuels, sans l'état activé ou non. */
object Looks {
    const val MAX = 24

    fun encode(c: LedConfig): String = listOf(
        c.effect.name, c.zones.leds.joinToString(","), c.palette.joinToString(","),
        c.rings.name, c.points, c.motion.name, c.brightness, c.speed, c.custom?.encode().orEmpty(),
    ).joinToString(";")

    /** null si le texte est abîmé ou vient d'un effet qui n'existe plus. */
    fun decode(text: String): LedConfig? = runCatching {
        val p = text.split(";")
        fun colors(i: Int) = p[i].split(",").map { it.toInt() }
        LedConfig(
            effect = Effect.valueOf(p[0]),
            zones = Frame(colors(1)),
            palette = colors(2).also { require(it.size in Palettes.MIN..Palettes.MAX) },
            rings = Rings.valueOf(p[3]),
            points = p[4].toInt().coerceIn(1, Frame.RING),
            motion = Motion.valueOf(p[5]),
            brightness = p[6].toFloat().also { require(it.isFinite()) }.coerceIn(0f, 1f),
            speed = p[7].toFloat().also { require(it.isFinite()) }.coerceIn(0f, 1f),
            custom = p.getOrNull(8)?.let(Creation::decode), // absent avant la version 3.3
        )
    }.getOrNull()
}
