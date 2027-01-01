package io.github.thorleds

import java.net.URLDecoder
import java.net.URLEncoder
import kotlin.math.floor

/** Animation dessinée par l'utilisateur : une suite d'images de 8 LED. */
data class Creation(
    val id: String,
    val name: String,
    val steps: List<Frame>,
    /** Fondu d'une image à l'autre, sinon changement net. */
    val smooth: Boolean = true,
    /** Repart en arrière à la fin au lieu de reprendre au début. */
    val bounce: Boolean = false,
) {
    /** false tant que toutes les images sont noires. */
    val visible get() = steps.any { step -> step.leds.any { it != 0 } }

    /** Images dans l'ordre de lecture. */
    private val order: List<Int>
        get() = steps.indices.toList().let { if (bounce && steps.size > 2) it + it.drop(1).dropLast(1).reversed() else it }

    /** Rang de l'image jouée, et avancement (0 à 1) vers la suivante. */
    private fun position(timeMs: Long, speed: Float): Pair<Int, Float> {
        val t = timeMs.toDouble() / stepMs(speed)
        return floor(t).toLong().mod(order.size) to (t - floor(t)).toFloat()
    }

    fun stepAt(timeMs: Long, speed: Float) = order[position(timeMs, speed).first]

    fun frameAt(timeMs: Long, speed: Float): Frame {
        val (rank, progress) = position(timeMs, speed)
        val current = steps[order[rank]]
        if (!smooth) return current
        val next = steps[order[(rank + 1) % order.size]]
        return Frame(current.leds.zip(next.leds) { a, b -> Effects.blend(a, b, progress) })
    }

    fun encode() = listOf(
        id, URLEncoder.encode(name, "UTF-8"), if (smooth) 1 else 0, if (bounce) 1 else 0,
        steps.joinToString(":") { it.leds.joinToString(",") },
    ).joinToString("|")

    companion object {
        const val MAX_STEPS = 16
        const val MAX_COUNT = 30
        const val MAX_NAME = 24
        val BLACK = Frame(0, 0)
        private val ID = Regex("[A-Za-z0-9-]{1,40}")

        /**
         * De 1,5 s à 0,18 s par image : même en alternant noir et blanc d'un coup, on reste
         * sous 3 éclats par seconde.
         */
        fun stepMs(speed: Float) = (1_500 - 1_320 * speed.coerceIn(0f, 1f)).toLong()

        fun decode(text: String): Creation? = runCatching {
            val p = text.split("|")
            Creation(
                p[0].also { require(ID.matches(it)) },
                cleanName(URLDecoder.decode(p[1], "UTF-8")).ifBlank { "Custom" },
                p[4].split(":").map { step -> Frame(step.split(",").map { it.toInt() and 0xFFFFFF }) }.take(MAX_STEPS),
                p[2] == "1", p[3] == "1",
            )
        }.getOrNull()

        fun cleanName(text: String) = text.filter { !it.isISOControl() }.take(MAX_NAME)

        /** 4 couleurs qui tournent en miroir, à modifier. */
        fun example(id: String, name: String): Creation {
            val first = Frame.build { side, p -> EXAMPLE[if (side == 0) p else Frame.RING - 1 - p] }
            return Creation(id, name, generateSequence(first, ::turned).take(Frame.RING).toList())
        }

        /** Chaque anneau tourne d'une LED, en miroir. */
        fun turned(frame: Frame) = Frame.build { side, p -> frame.ring(side)[(if (side == 0) p - 1 else p + 1).mod(Frame.RING)] }

        /** Recopie l'anneau gauche à droite, en miroir. */
        fun mirrored(frame: Frame) = Frame(frame.ring(0) + listOf(1, 0, 3, 2).map { frame.ring(0)[it] })

        private val EXAMPLE = listOf(0xFF0040, 0xFFA000, 0x00D0FF, 0x000000)
    }
}
