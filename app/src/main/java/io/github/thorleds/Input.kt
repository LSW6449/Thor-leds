package io.github.thorleds

import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.hypot

/** Boutons dans l'ordre des bits envoyés par le programme natif. */
enum class Button(val side: Int, /** LED proches du bouton ; vide = tout l'anneau. */ val leds: Set<Int> = emptySet()) {
    SOUTH(1, setOf(Frame.BL, Frame.BR)),
    EAST(1, setOf(Frame.TR, Frame.BR)),
    WEST(1, setOf(Frame.TL, Frame.BL)),
    NORTH(1, setOf(Frame.TL, Frame.TR)),
    L1(0), R1(1), L2(0), R2(1), SELECT(0), START(1), L3(0), R3(1),
    UP(0, setOf(Frame.TL, Frame.TR)),
    DOWN(0, setOf(Frame.BL, Frame.BR)),
    LEFT(0, setOf(Frame.TL, Frame.BL)),
    RIGHT(0, setOf(Frame.TR, Frame.BR)),
}

/** Position d'un joystick, de -1 à 1 ; y est positif vers le bas. */
data class Stick(val x: Float = 0f, val y: Float = 0f) {
    /** Inclinaison de 0 à 1, sans le petit jeu autour du centre. */
    val tilt get() = ((hypot(x, y) - 0.15f) / 0.75f).coerceIn(0f, 1f)
}

data class Press(val button: Button, val timeMs: Long)

/** État de la manette. [presses] : appuis récents, du plus ancien au plus récent. */
data class Input(
    val sticks: List<Stick> = listOf(Stick(), Stick()),
    val triggers: List<Float> = listOf(0f, 0f),
    val presses: List<Press> = emptyList(),
    /** Dernier appui de chaque côté, même ancien. */
    val last: List<Press?> = listOf(null, null),
    /** Pour chaque LED, dernier instant où un stick penchait nettement vers elle. */
    val trail: List<Long?> = List(Frame.SIZE) { null },
    /** Les 4 derniers boutons de chaque côté, du plus récent au plus ancien. */
    val history: List<List<Button>> = listOf(emptyList(), emptyList()),
    val energy: Float = 0f,
    val energyTimeMs: Long = 0,
) {
    /** De 0 (repos) à 1 (action intense) ; retombe tout seul, en [halfMs] environ. */
    fun energyAt(timeMs: Long, halfMs: Float): Float =
        (energy * exp(-(timeMs - energyTimeMs).coerceAtLeast(0) * 0.693f / halfMs)).coerceIn(0f, 1f)
}

/** Transforme les états bruts du programme natif en [Input]. */
class InputTracker {
    var input = Input()
        private set
    private var held = 0

    /** [message] : x et y gauche, x et y droite (signés), gâchettes (0 à 255), boutons (16 bits). */
    fun update(message: ByteArray, timeMs: Long): Input {
        fun axis(i: Int) = (message[i] / 127f).coerceIn(-1f, 1f)
        fun unsigned(i: Int) = message[i].toInt() and 0xFF
        val sticks = listOf(Stick(axis(0), axis(1)), Stick(axis(2), axis(3)))
        val triggers = listOf(unsigned(4) / 255f, unsigned(5) / 255f)
        var buttons = unsigned(6) or (unsigned(7) shl 8)
        // Les gâchettes sont analogiques : à mi-course, on compte un appui.
        if (triggers[0] > 0.5f) buttons = buttons or (1 shl Button.L2.ordinal)
        if (triggers[1] > 0.5f) buttons = buttons or (1 shl Button.R2.ordinal)

        val pressed = Button.entries.filter { buttons and held.inv() and (1 shl it.ordinal) != 0 }
        held = buttons
        val moved = sticks.zip(input.sticks).map { (a, b) -> abs(a.x - b.x) + abs(a.y - b.y) }.sum()
        input = Input(
            sticks, triggers,
            (input.presses.filter { timeMs - it.timeMs < KEEP_MS } + pressed.map { Press(it, timeMs) }).takeLast(12),
            List(2) { side -> pressed.lastOrNull { it.side == side }?.let { Press(it, timeMs) } ?: input.last[side] },
            // L'état précédent a duré jusqu'à maintenant : un stick tenu immobile n'envoie rien.
            List(Frame.SIZE) { i ->
                val stick = input.sticks[i / Frame.RING]
                if (stick.tilt * Effects.toward(stick, i % Frame.RING) > 0.5f) timeMs else input.trail[i]
            },
            List(2) { side -> (pressed.filter { it.side == side }.reversed() + input.history[side]).take(Frame.RING) },
            (input.energyAt(timeMs, ENERGY_HALF_MS) + pressed.size * 0.14f + moved * 0.03f).coerceAtMost(1f),
            timeMs,
        )
        return input
    }

    companion object {
        const val MESSAGE_SIZE = 8
        const val ENERGY_HALF_MS = 1500f
        private const val KEEP_MS = 2500L
    }
}
