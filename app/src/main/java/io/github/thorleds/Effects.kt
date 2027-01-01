package io.github.thorleds

import androidx.annotation.StringRes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

enum class Kind(@param:StringRes val label: Int) {
    ZONES(R.string.kind_colors),
    PALETTE(R.string.kind_motion),
    GLOW(R.string.kind_glow),
    REACTIVE(R.string.kind_controller),
    OTHER(R.string.kind_auto),
    CREATED(R.string.kind_creations),
}

enum class Effect(@param:StringRes val label: Int, @param:StringRes val hint: Int, val kind: Kind, val animated: Boolean) {
    STATIC(R.string.effect_static, R.string.effect_static_hint, Kind.ZONES, false),
    BREATHING(R.string.effect_breathing, R.string.effect_breathing_hint, Kind.ZONES, true),
    HEARTBEAT(R.string.effect_heartbeat, R.string.effect_heartbeat_hint, Kind.ZONES, true),
    CANDLE(R.string.effect_candle, R.string.effect_candle_hint, Kind.ZONES, true),
    RELAY(R.string.effect_relay, R.string.effect_relay_hint, Kind.ZONES, true),
    SHINE(R.string.effect_shine, R.string.effect_shine_hint, Kind.ZONES, true),
    SPIN(R.string.effect_spin, R.string.effect_spin_hint, Kind.ZONES, true),
    SWAP(R.string.effect_swap, R.string.effect_swap_hint, Kind.ZONES, true),
    SWELL(R.string.effect_swell, R.string.effect_swell_hint, Kind.ZONES, true),
    NIGHTLIGHT(R.string.effect_nightlight, R.string.effect_nightlight_hint, Kind.ZONES, true),
    DRIFT(R.string.effect_drift, R.string.effect_drift_hint, Kind.ZONES, true),
    WINK(R.string.effect_wink, R.string.effect_wink_hint, Kind.ZONES, true),
    STEPS(R.string.effect_steps, R.string.effect_steps_hint, Kind.ZONES, true),
    CRESCENDO(R.string.effect_crescendo, R.string.effect_crescendo_hint, Kind.ZONES, true),
    PATROL(R.string.effect_patrol, R.string.effect_patrol_hint, Kind.ZONES, true),
    SCREEN(R.string.effect_screen, R.string.effect_screen_hint, Kind.OTHER, true),
    WAVE(R.string.effect_wave, R.string.effect_wave_hint, Kind.PALETTE, true),
    SWIRL(R.string.effect_swirl, R.string.effect_swirl_hint, Kind.PALETTE, true),
    COMET(R.string.effect_comet, R.string.effect_comet_hint, Kind.PALETTE, true),
    POINTS(R.string.effect_points, R.string.effect_points_hint, Kind.PALETTE, true),
    INFINITY(R.string.effect_infinity, R.string.effect_infinity_hint, Kind.PALETTE, true),
    CROSS(R.string.effect_cross, R.string.effect_cross_hint, Kind.PALETTE, true),
    GARLAND(R.string.effect_garland, R.string.effect_garland_hint, Kind.GLOW, true),
    ORBIT(R.string.effect_orbit, R.string.effect_orbit_hint, Kind.PALETTE, true),
    FILL(R.string.effect_fill, R.string.effect_fill_hint, Kind.PALETTE, true),
    ALTERNATE(R.string.effect_alternate, R.string.effect_alternate_hint, Kind.GLOW, true),
    AURORA(R.string.effect_aurora, R.string.effect_aurora_hint, Kind.GLOW, true),
    CYCLE(R.string.effect_cycle, R.string.effect_cycle_hint, Kind.GLOW, true),
    PINGPONG(R.string.effect_pingpong, R.string.effect_pingpong_hint, Kind.PALETTE, true),
    SNAKE(R.string.effect_snake, R.string.effect_snake_hint, Kind.PALETTE, true),
    HOURGLASS(R.string.effect_hourglass, R.string.effect_hourglass_hint, Kind.PALETTE, true),
    RAIN(R.string.effect_rain, R.string.effect_rain_hint, Kind.PALETTE, true),
    PENDULUM(R.string.effect_pendulum, R.string.effect_pendulum_hint, Kind.PALETTE, true),
    GEARS(R.string.effect_gears, R.string.effect_gears_hint, Kind.PALETTE, true),
    ECLIPSE(R.string.effect_eclipse, R.string.effect_eclipse_hint, Kind.PALETTE, true),
    SCAN(R.string.effect_scan, R.string.effect_scan_hint, Kind.PALETTE, true),
    ZIGZAG(R.string.effect_zigzag, R.string.effect_zigzag_hint, Kind.PALETTE, true),
    CHASE(R.string.effect_chase, R.string.effect_chase_hint, Kind.PALETTE, true),
    BOUNCE(R.string.effect_bounce, R.string.effect_bounce_hint, Kind.PALETTE, true),
    DOORS(R.string.effect_doors, R.string.effect_doors_hint, Kind.PALETTE, true),
    WINDMILL(R.string.effect_windmill, R.string.effect_windmill_hint, Kind.PALETTE, true),
    TORNADO(R.string.effect_tornado, R.string.effect_tornado_hint, Kind.PALETTE, true),
    DOMINO(R.string.effect_domino, R.string.effect_domino_hint, Kind.PALETTE, true),
    BEAMS(R.string.effect_beams, R.string.effect_beams_hint, Kind.PALETTE, true),
    HELIX(R.string.effect_helix, R.string.effect_helix_hint, Kind.PALETTE, true),
    BATON(R.string.effect_baton, R.string.effect_baton_hint, Kind.PALETTE, true),
    FAN(R.string.effect_fan, R.string.effect_fan_hint, Kind.PALETTE, true),
    COLLISION(R.string.effect_collision, R.string.effect_collision_hint, Kind.PALETTE, true),
    KALEIDOSCOPE(R.string.effect_kaleidoscope, R.string.effect_kaleidoscope_hint, Kind.PALETTE, true),
    SPIRAL(R.string.effect_spiral, R.string.effect_spiral_hint, Kind.PALETTE, true),
    YOYO(R.string.effect_yoyo, R.string.effect_yoyo_hint, Kind.PALETTE, true),
    GEYSER(R.string.effect_geyser, R.string.effect_geyser_hint, Kind.PALETTE, true),
    CARDS(R.string.effect_cards, R.string.effect_cards_hint, Kind.PALETTE, true),
    SCALES(R.string.effect_scales, R.string.effect_scales_hint, Kind.GLOW, true),
    FEATHER(R.string.effect_feather, R.string.effect_feather_hint, Kind.GLOW, true),
    STAINED_GLASS(R.string.effect_stained_glass, R.string.effect_stained_glass_hint, Kind.GLOW, true),
    MIRAGE(R.string.effect_mirage, R.string.effect_mirage_hint, Kind.GLOW, true),
    OPAL(R.string.effect_opal, R.string.effect_opal_hint, Kind.GLOW, true),
    PULSAR(R.string.effect_pulsar, R.string.effect_pulsar_hint, Kind.GLOW, true),
    SILK(R.string.effect_silk, R.string.effect_silk_hint, Kind.GLOW, true),
    EMBERS(R.string.effect_embers, R.string.effect_embers_hint, Kind.GLOW, true),
    BUBBLES(R.string.effect_bubbles, R.string.effect_bubbles_hint, Kind.GLOW, true),
    PETALS(R.string.effect_petals, R.string.effect_petals_hint, Kind.GLOW, true),
    JELLYFISH(R.string.effect_jellyfish, R.string.effect_jellyfish_hint, Kind.GLOW, true),
    NEBULA(R.string.effect_nebula, R.string.effect_nebula_hint, Kind.GLOW, true),
    CONFETTI(R.string.effect_confetti, R.string.effect_confetti_hint, Kind.GLOW, true),
    LAVA(R.string.effect_lava, R.string.effect_lava_hint, Kind.GLOW, true),
    FIREFLIES(R.string.effect_fireflies, R.string.effect_fireflies_hint, Kind.GLOW, true),
    TIDE(R.string.effect_tide, R.string.effect_tide_hint, Kind.GLOW, true),
    SPARKLE(R.string.effect_sparkle, R.string.effect_sparkle_hint, Kind.GLOW, true),
    DIRECTION(R.string.effect_direction, R.string.effect_direction_hint, Kind.REACTIVE, true),
    WHEEL(R.string.effect_wheel, R.string.effect_wheel_hint, Kind.REACTIVE, true),
    IMPACT(R.string.effect_impact, R.string.effect_impact_hint, Kind.REACTIVE, true),
    RICOCHET(R.string.effect_ricochet, R.string.effect_ricochet_hint, Kind.REACTIVE, true),
    TRIGGERS(R.string.effect_triggers, R.string.effect_triggers_hint, Kind.REACTIVE, true),
    ENERGY(R.string.effect_energy, R.string.effect_energy_hint, Kind.REACTIVE, true),
    PAINT(R.string.effect_paint, R.string.effect_paint_hint, Kind.REACTIVE, true),
    ECHO(R.string.effect_echo, R.string.effect_echo_hint, Kind.REACTIVE, true),
    TILT(R.string.effect_tilt, R.string.effect_tilt_hint, Kind.REACTIVE, true),
    DUO(R.string.effect_duo, R.string.effect_duo_hint, Kind.REACTIVE, true),
    COMBO(R.string.effect_combo, R.string.effect_combo_hint, Kind.REACTIVE, true),
    FIREWORK(R.string.effect_firework, R.string.effect_firework_hint, Kind.REACTIVE, true),
    SHADOW(R.string.effect_shadow, R.string.effect_shadow_hint, Kind.REACTIVE, true),
    CHARGE(R.string.effect_charge, R.string.effect_charge_hint, Kind.REACTIVE, true),
    PIANO(R.string.effect_piano, R.string.effect_piano_hint, Kind.REACTIVE, true),
    TWINS(R.string.effect_twins, R.string.effect_twins_hint, Kind.REACTIVE, true),
    SHOCKWAVE(R.string.effect_shockwave, R.string.effect_shockwave_hint, Kind.REACTIVE, true),
    TUG(R.string.effect_tug, R.string.effect_tug_hint, Kind.REACTIVE, true),
    MEMORY(R.string.effect_memory, R.string.effect_memory_hint, Kind.REACTIVE, true),
    TRAIL(R.string.effect_trail, R.string.effect_trail_hint, Kind.REACTIVE, true),
    SONAR(R.string.effect_sonar, R.string.effect_sonar_hint, Kind.REACTIVE, true),
    PILOT(R.string.effect_pilot, R.string.effect_pilot_hint, Kind.REACTIVE, true),
    RAINBOW(R.string.effect_rainbow, R.string.effect_rainbow_hint, Kind.OTHER, true),
    FIRE(R.string.effect_fire, R.string.effect_fire_hint, Kind.OTHER, true),
    PRISM(R.string.effect_prism, R.string.effect_prism_hint, Kind.OTHER, true),
    STORM(R.string.effect_storm, R.string.effect_storm_hint, Kind.OTHER, true),
    OCEAN(R.string.effect_ocean, R.string.effect_ocean_hint, Kind.OTHER, true),
    SUNSET(R.string.effect_sunset, R.string.effect_sunset_hint, Kind.OTHER, true),
    MATRIX(R.string.effect_matrix, R.string.effect_matrix_hint, Kind.OTHER, true),
    LIGHTHOUSE(R.string.effect_lighthouse, R.string.effect_lighthouse_hint, Kind.OTHER, true),
    FOREST(R.string.effect_forest, R.string.effect_forest_hint, Kind.OTHER, true),
    CHRISTMAS(R.string.effect_christmas, R.string.effect_christmas_hint, Kind.OTHER, true),
    HALLOWEEN(R.string.effect_halloween, R.string.effect_halloween_hint, Kind.OTHER, true),
    SNOW(R.string.effect_snow, R.string.effect_snow_hint, Kind.OTHER, true),
    AQUARIUM(R.string.effect_aquarium, R.string.effect_aquarium_hint, Kind.OTHER, true),
    GOLD(R.string.effect_gold, R.string.effect_gold_hint, Kind.OTHER, true),
    HOLOGRAM(R.string.effect_hologram, R.string.effect_hologram_hint, Kind.OTHER, true),
    GOBBLER(R.string.effect_gobbler, R.string.effect_gobbler_hint, Kind.OTHER, true),
    CANDY(R.string.effect_candy, R.string.effect_candy_hint, Kind.OTHER, true),
    TRAFFIC(R.string.effect_traffic, R.string.effect_traffic_hint, Kind.OTHER, true),
    TOXIC(R.string.effect_toxic, R.string.effect_toxic_hint, Kind.OTHER, true),
    SIREN(R.string.effect_siren, R.string.effect_siren_hint, Kind.OTHER, true),
    BATTERY(R.string.effect_battery, R.string.effect_battery_hint, Kind.OTHER, false),
    GAUGE(R.string.effect_gauge, R.string.effect_gauge_hint, Kind.OTHER, false),
    OFF(R.string.effect_off, R.string.effect_off_hint, Kind.OTHER, false),
    CUSTOM(R.string.effect_custom, R.string.effect_custom_hint, Kind.CREATED, true);

    /** Effets qu'on peut limiter à un seul anneau, l'autre gardant ses couleurs fixes. */
    val perRing get() = kind != Kind.ZONES && this !in setOf(BATTERY, GAUGE, OFF, CUSTOM)
}

/** Effets qui utilisent la palette, le nombre de points et la vitesse. */
val Effect.usesPalette get() = kind == Kind.PALETTE || kind == Kind.GLOW || (kind == Kind.REACTIVE && this !in setOf(Effect.WHEEL, Effect.PIANO, Effect.PILOT))
val Effect.usesPoints get() = this == Effect.POINTS || this == Effect.INFINITY
val Effect.usesSpeed
    get() = animated && this !in setOf(Effect.DIRECTION, Effect.WHEEL, Effect.TRIGGERS, Effect.PAINT, Effect.TILT, Effect.COMBO, Effect.SHADOW, Effect.CHARGE, Effect.TWINS, Effect.TUG, Effect.MEMORY, Effect.PILOT)

enum class Motion(@param:StringRes val label: Int) { TURN(R.string.motion_turn), BLINK(R.string.motion_blink), BOTH(R.string.both) }

enum class Rings(@param:StringRes val label: Int) { BOTH(R.string.both), LEFT(R.string.left), RIGHT(R.string.right) }

/**
 * Couleurs 0xRRGGBB des 8 LED : anneau gauche puis droit, et sur chaque anneau dans le sens
 * horaire depuis le haut à gauche ([TL], [TR], [BR], [BL]).
 */
data class Frame(val leds: List<Int>) {
    init { require(leds.size == SIZE) }

    constructor(left: Int, right: Int) : this(List(SIZE) { if (it < RING) left else right })

    inline fun map(f: (Int) -> Int) = Frame(leds.map(f))
    fun ring(side: Int) = leds.subList(side * RING, (side + 1) * RING)

    companion object {
        const val RING = 4
        const val SIZE = 8
        const val TL = 0
        const val TR = 1
        const val BR = 2
        const val BL = 3

        /** [color] reçoit le côté (0 = gauche, 1 = droite) et la position sur l'anneau. */
        inline fun build(color: (side: Int, position: Int) -> Int) = Frame(List(SIZE) { color(it / RING, it % RING) })
    }
}

/** Ordre de câblage des LED sur les puces du Thor. */
object Channels {
    const val COUNT = Frame.SIZE * 3

    // Position de la 1re, 2e, 3e et 4e LED de chaque puce (relevé sur un Thor par le projet StickLab).
    private val WIRING = listOf(
        listOf(Frame.TL, Frame.BL, Frame.BR, Frame.TR),
        listOf(Frame.BL, Frame.TL, Frame.TR, Frame.BR),
    )

    fun encode(frame: Frame): ByteArray = WIRING.flatMapIndexed { side, order ->
        order.flatMap { position ->
            val c = frame.ring(side)[position]
            listOf((c shr 16).toByte(), (c shr 8).toByte(), c.toByte())
        }
    }.toByteArray()
}

/** [brightness] et [speed] vont de 0 à 1. */
data class LedConfig(
    val active: Boolean = false,
    val effect: Effect = Effect.STATIC,
    val zones: Frame = Frame(0x2BE0D8, 0xFF4D8D),
    val palette: List<Int> = Palettes.all.first().colors,
    val rings: Rings = Rings.BOTH,
    val points: Int = 3,
    val motion: Motion = Motion.TURN,
    /** Animation jouée par [Effect.CUSTOM]. */
    val custom: Creation? = null,
    val brightness: Float = 0.5f,
    val speed: Float = 0.5f,
)

class Palette(@param:StringRes val name: Int, val colors: List<Int>)

object Palettes {
    const val MIN = 2
    const val MAX = 6
    val all = listOf(
        Palette(R.string.palette_neon, listOf(0x00E5FF, 0xFF00C8, 0x7A00FF)),
        Palette(R.string.palette_dusk, listOf(0xFF3D00, 0xFF0066, 0x6A00FF)),
        Palette(R.string.palette_ocean, listOf(0x0030FF, 0x00B4FF, 0x00FFC0)),
        Palette(R.string.palette_ember, listOf(0xFF0000, 0xFF5A00, 0xFFB000)),
        Palette(R.string.palette_jungle, listOf(0x00FF40, 0xB0FF00, 0x00A060)),
        Palette(R.string.palette_candy, listOf(0xFF4D8D, 0xFFFFFF, 0x2BE0D8)),
        Palette(R.string.palette_cyber, listOf(0xFFE600, 0xFF0080, 0x00D0FF)),
        Palette(R.string.palette_arctic, listOf(0xFFFFFF, 0x50C8FF, 0x2040FF)),
        Palette(R.string.palette_amethyst, listOf(0x8000FF, 0xD040FF, 0x3000C0)),
        Palette(R.string.palette_cherry, listOf(0xFF2060, 0xFF90B0, 0xFF4020)),
        Palette(R.string.palette_party, listOf(0xFF0000, 0xFFC000, 0x00FF40, 0x0060FF)),
        Palette(R.string.palette_lagoon, listOf(0x00FFD0, 0x00A0FF, 0xB0FFE0)),
        Palette(R.string.palette_volcano, listOf(0xFF1000, 0x8000FF, 0xFF7000)),
        Palette(R.string.palette_mint, listOf(0x00FF90, 0xD0FFF0, 0x00C0A0)),
        Palette(R.string.palette_citrus, listOf(0xFFD000, 0xFF6000, 0xA0FF00)),
        Palette(R.string.palette_galaxy, listOf(0x2000FF, 0xFF00A0, 0x00C0FF, 0x6000C0)),
        Palette(R.string.palette_pastel, listOf(0xFF90C0, 0x90C0FF, 0xA0FFB0, 0xFFE090)),
        Palette(R.string.palette_gold, listOf(0xFFA000, 0xFFE080, 0xFF6000)),
        Palette(R.string.palette_toxic, listOf(0x60FF00, 0x8000FF)),
        Palette(R.string.palette_flamingo, listOf(0xFF4060, 0xFF9060, 0xFF00A0)),
        Palette(R.string.palette_midnight, listOf(0x0010FF, 0x5000FF, 0x0060C0)),
        Palette(R.string.palette_france, listOf(0x0030FF, 0xFFFFFF, 0xFF0000)),
        Palette(R.string.palette_spectrum, listOf(0xFF0000, 0xFFA000, 0x40FF00, 0x00FFD0, 0x0040FF, 0xC000FF)),
        Palette(R.string.palette_duel, listOf(0xFF0000, 0x0030FF)),
    )
}

/** Calculs purs, sans dépendance Android, pour pouvoir être testés sur PC. */
object Effects {

    /** [screen] : couleurs tirées de l'écran, null tant que la capture n'est pas lancée. */
    fun frame(config: LedConfig, timeMs: Long, batteryPercent: Int, screen: Frame? = null, input: Input = Input()): Frame {
        val raw = raw(config, timeMs, batteryPercent, screen, input)
        val merged = if (!config.effect.perRing) raw else when (config.rings) {
            Rings.BOTH -> raw
            Rings.LEFT -> Frame(raw.ring(0) + config.zones.ring(1))
            Rings.RIGHT -> Frame(config.zones.ring(0) + raw.ring(1))
        }
        return merged.map { scale(it, config.brightness) }
    }

    private fun raw(config: LedConfig, timeMs: Long, battery: Int, screen: Frame?, input: Input): Frame {
        val period = periodMs(config.speed)
        val turns = timeMs.toDouble() / period
        val phase = turn(turns)
        val both = config.rings == Rings.BOTH
        fun palette(offset: Float) = sample(config.palette, phase + offset)
        fun rainbow(offset: Float) = hsv((phase + offset) * 360f, 1f, 1f)

        return when (config.effect) {
            Effect.OFF -> Frame(0, 0)
            Effect.STATIC -> config.zones
            Effect.CUSTOM -> config.custom?.frameAt(timeMs, config.speed) ?: config.zones
            Effect.BREATHING -> config.zones.map { scale(it, wave(phase)) }
            Effect.HEARTBEAT -> heartbeat(turn(turns * 2)).let { level -> config.zones.map { scale(it, level) } }
            Effect.CANDLE -> Frame.build { side, p ->
                // Chaque anneau vacille d'un bloc, avec une légère différence entre ses LED.
                val flicker = 0.7f * noise(turns * 10, side) + 0.3f * noise(turns * 14, 10 + side * Frame.RING + p)
                scale(config.zones.ring(side)[p], 0.35f + 0.65f * flicker)
            }
            Effect.RELAY -> {
                val moved = turn(turns / 2) * Frame.SIZE
                Frame.build { side, p -> scale(config.zones.ring(side)[p], 0.1f + 0.9f * near(EIGHT[side][p] - moved, Frame.SIZE)) }
            }
            Effect.SHINE -> {
                // L'éclat fait le tour, puis laisse les couleurs seules un moment.
                val moved = phase * (Frame.SIZE + 5) - 1
                Frame.build { side, p ->
                    val shine = (1 - abs(EIGHT[side][p] - moved) / 1.4f).coerceIn(0f, 1f)
                    blend(scale(config.zones.ring(side)[p], 0.55f), 0xFFFFFF, shine)
                }
            }
            Effect.SPIN -> {
                val moved = phase * Frame.RING
                val step = moved.toInt()
                Frame.build { side, p ->
                    val ring = config.zones.ring(side)
                    // LED située [back] crans en arrière dans le sens de rotation.
                    fun behind(back: Int) = ring[clockwise(side, (clockwise(side, p) - back).mod(Frame.RING))]
                    blend(behind(step), behind(step + 1), moved - step)
                }
            }
            Effect.SWAP -> {
                // Les couleurs tiennent un moment à chaque bout.
                val amount = (wave(phase) * 2 - 0.5f).coerceIn(0f, 1f)
                Frame.build { side, p -> blend(config.zones.ring(side)[p], config.zones.ring(1 - side)[p], amount) }
            }
            Effect.SWELL -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                scale(config.zones.ring(side)[p], 0.15f + 0.85f * wave(turn(turns - column * 0.2)))
            }
            Effect.NIGHTLIGHT -> Frame.build { side, p ->
                scale(config.zones.ring(side)[p], 0.18f + 0.14f * noise(turns, 170 + side))
            }
            Effect.DRIFT -> Frame.build { side, p ->
                val color = config.zones.ring(side)[p]
                // Décaler les composantes fait tourner la teinte d'un tiers de tour ; on n'en prend qu'une partie.
                val turned = (color and 0xFFFF shl 8) or (color shr 16)
                blend(color, turned, 0.45f * wave(turn(turns / 2 - side * 0.15)))
            }
            Effect.WINK -> {
                val winking = (floor(turns / 2).toLong() % 2).toInt()
                val closed = (1 - abs(turn(turns / 2) - 0.5f) / 0.12f).coerceIn(0f, 1f)
                Frame.build { side, p -> scale(config.zones.ring(side)[p], if (side == winking) 1 - 0.96f * closed else 1f) }
            }
            Effect.STEPS -> Frame.build { side, p ->
                val level = wave(phase).let { if (side == 0) 1 - it else it }
                scale(config.zones.ring(side)[p], 0.08f + 0.92f * level * level)
            }
            Effect.CRESCENDO -> {
                val level = if (phase < 0.8f) phase / 0.8f else (1 - phase) / 0.2f
                config.zones.map { scale(it, 0.05f + 0.95f * level * level) }
            }
            Effect.PATROL -> {
                val moved = turn(turns / 2) * Frame.SIZE
                Frame.build { side, p -> scale(config.zones.ring(side)[p], 1 - 0.97f * near(EIGHT[side][p] - moved, Frame.SIZE)) }
            }
            Effect.SCREEN -> screen ?: config.zones
            // Les colonnes de LED se suivent de gauche à droite, à travers les deux anneaux.
            Effect.WAVE -> Frame.build { side, p ->
                val column = (if (isRight(p)) 1 else 0) + if (both) side * 2 else 0
                palette(-column * if (both) 0.2f else 0.35f)
            }
            Effect.SWIRL -> Frame.build { side, p -> palette(-clockwise(side, p) / 4f) }
            Effect.COMET -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                Frame.build { side, p ->
                    val behind = turn(phase.toDouble() - clockwise(side, p) / 4f)
                    scale(color, (1 - behind) * (1 - behind))
                }
            }
            Effect.POINTS -> {
                val n = config.points
                val moved = if (config.motion == Motion.BLINK) 0f else phase * Frame.RING
                Frame.build { side, p ->
                    sum(n) { i ->
                        // Deux points se font face ; sinon ils se suivent.
                        val start = if (n == 2) i * 2 else i
                        val near = near(clockwise(side, p) - start - moved, Frame.RING)
                        // Jamais plus de 1,4 clignotement par seconde, et toujours en fondu.
                        val lit = if (config.motion == Motion.TURN) 1f else blink(turn(turns * 2 + i.toDouble() / n))
                        scale(config.palette[i % config.palette.size], near * lit)
                    }
                }
            }
            Effect.INFINITY -> {
                val length = if (both) Frame.SIZE else Frame.RING
                val moved = (if (both) turn(turns / 2) else phase) * length
                Frame.build { side, p ->
                    val place = if (both) EIGHT[side][p] else clockwise(side, p)
                    sum(config.points) { i ->
                        val near = near(place - moved - i * length / config.points.toFloat(), length)
                        scale(config.palette[i % config.palette.size], near)
                    }
                }
            }
            Effect.CROSS -> {
                val position = turn(turns / config.palette.size)
                val colors = List(2) { sample(config.palette, position + it.toFloat() / config.palette.size) }
                Frame.build { side, p ->
                    sum(2) { i ->
                        val moved = phase * Frame.RING * if (i == 0) 1 else -1
                        scale(colors[i], near(clockwise(side, p) - moved, Frame.RING))
                    }
                }
            }
            Effect.GARLAND -> Frame(List(Frame.SIZE) {
                val offset = mix(it + 77) % 100 / 100.0
                scale(config.palette[it % config.palette.size], 0.06f + 0.94f * blink(turn(turns * (1 + it % 3 * 0.35) + offset)))
            })
            Effect.SNAKE -> {
                val length = if (both) Frame.SIZE else Frame.RING
                val head = (if (both) turn(turns / 2) else phase) * length
                val body = 1 + (length - 3) * wave(turn(turns / 5))
                Frame.build { side, p ->
                    val place = if (both) EIGHT[side][p] else clockwise(side, p)
                    val behind = (head - place).mod(length.toFloat())
                    // La tête avance en fondu sur la LED suivante ; la queue s'efface de même.
                    val lit = maxOf((body - behind).coerceIn(0f, 1f), behind - (length - 1))
                    val color = if (behind > length - 1) 0f else behind / length
                    scale(sample(config.palette, color), lit)
                }
            }
            Effect.HOURGLASS -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                val poured = wave(turn(turns / 2))
                Frame.build { side, p ->
                    val bottom = p == Frame.BL || p == Frame.BR
                    val lit = if (both) {
                        // Chaque anneau se vide par le haut et se remplit par le bas.
                        val level = (if (side == 0) 1 - poured else poured) * 2
                        if (bottom) level else level - 1
                    } else if (bottom) poured else 1 - poured
                    scale(color, 0.05f + 0.95f * lit.coerceIn(0f, 1f))
                }
            }
            Effect.RAIN -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                val t = turns * 2 + column * 0.37
                val color = config.palette[mix(floor(t).toLong().toInt() * 4 + column) % config.palette.size]
                // La goutte passe en haut, puis en bas.
                val center = if (p == Frame.BL || p == Frame.BR) 0.62f else 0.3f
                scale(color, 1 - abs(turn(t) - center) / 0.3f)
            }
            Effect.PENDULUM -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                val position = 3 * wave(phase)
                Frame.build { side, p ->
                    // En miroir d'un anneau à l'autre.
                    val place = SWING.indexOf(p).let { if (side == 0) it else 3 - it }
                    scale(color, 1 - abs(place - position) / 1.3f)
                }
            }
            Effect.GEARS -> {
                val x = turns * 2
                val t = (turn(x) * 2.5f).coerceAtMost(1f)
                val moved = (floor(x).toLong() % 12).toFloat() + t * t * (3 - 2 * t)
                Frame.build { side, p ->
                    // Deux dents de chaque couleur : l'anneau garde un dessin régulier.
                    val place = (clockwise(side, p) - moved).mod(2f)
                    blend(config.palette[0], config.palette[1], 1 - abs(place - 1))
                }
            }
            Effect.ECLIPSE -> {
                val color = sample(config.palette, turn(turns / 4))
                Frame.build { side, p -> scale(color, 1 - 0.97f * near(clockwise(side, p) - phase * Frame.RING, Frame.RING)) }
            }
            Effect.SCAN -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                val position = wave(phase) * if (both) 3 else 1
                Frame.build { side, p ->
                    val column = (if (isRight(p)) 1 else 0) + if (both) side * 2 else 0
                    scale(color, 1 - abs(column - position) / 1.3f)
                }
            }
            Effect.ZIGZAG -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                Frame.build { side, p ->
                    val place = ZIGZAG.indexOf(if (side == 0) p else Frame.RING - 1 - p)
                    scale(color, near(place - phase * Frame.RING, Frame.RING))
                }
            }
            Effect.CHASE -> {
                val fast = turn(turns * 1.5) * Frame.RING
                val slow = turn(turns / 2) * Frame.RING
                Frame.build { side, p ->
                    val place = clockwise(side, p)
                    add(
                        scale(config.palette[0], near(place - fast, Frame.RING)),
                        scale(config.palette[1], near(place - slow, Frame.RING)),
                    )
                }
            }
            Effect.BOUNCE -> Frame.build { side, p ->
                // Les deux balles rebondissent à tour de rôle.
                val fall = turn(turns * 1.5 + side * 0.5)
                val height = 4 * fall * (1 - fall)
                val color = sample(config.palette, turn(turns / 3) + side * 0.5f)
                scale(color, if (p == Frame.BL || p == Frame.BR) 1 - height else height)
            }
            Effect.DOORS -> {
                val open = (wave(phase) * 1.6f - 0.3f).coerceIn(0f, 1f)
                Frame.build { side, p ->
                    val outer = if (both) isRight(p) == (side == 1) else !isRight(p)
                    if (outer) scale(config.palette[0], 0.06f + 0.94f * open)
                    else scale(config.palette[1], 0.06f + 0.94f * (1 - open))
                }
            }
            Effect.WINDMILL -> {
                // Les rafales accélèrent et ralentissent les pales, sans jamais les arrêter.
                val angle = turns + 0.28 * sin(2 * PI * turns / 3)
                val color = sample(config.palette, turn(turns / config.palette.size))
                Frame.build { side, p -> scale(color, 0.04f + 0.96f * near(clockwise(side, p) - turn(angle) * Frame.RING, 2)) }
            }
            Effect.TORNADO -> {
                val angle = 2 * sin(2 * PI * turns / 6)
                Frame.build { side, p -> sample(config.palette, turn(angle) - clockwise(side, p) / 4f) }
            }
            Effect.DOMINO -> {
                val n = config.palette.size
                val index = (floor(turns / 2).toLong() % n).toInt()
                val reached = turn(turns / 2) * (Frame.SIZE + 2)
                Frame.build { side, p ->
                    // De gauche à droite, en haut puis en bas de chaque colonne.
                    val order = side * 4 + (if (isRight(p)) 2 else 0) + if (p == Frame.BL || p == Frame.BR) 1 else 0
                    blend(config.palette[index], config.palette[(index + 1) % n], (reached - order).coerceIn(0f, 1f))
                }
            }
            Effect.BEAMS -> {
                val last = if (both) 3 else 1
                val position = wave(phase) * last
                Frame.build { side, p ->
                    val column = (if (isRight(p)) 1 else 0) + if (both) side * 2 else 0
                    add(
                        scale(config.palette[0], 1 - abs(column - position) / 1.2f),
                        scale(config.palette[1], 1 - abs(last - column - position) / 1.2f),
                    )
                }
            }
            Effect.HELIX -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                val twist = wave(turn(turns - column * 0.18))
                val top = p == Frame.TL || p == Frame.TR
                val color = sample(config.palette, turn(turns / 6))
                val other = sample(config.palette, turn(turns / 6) + 1f / config.palette.size)
                blend(color, other, if (top) twist else 1 - twist)
            }
            Effect.BATON -> {
                val length = if (both) Frame.SIZE else Frame.RING
                val moved = (if (both) turn(turns / 2) else phase) * length
                val color = sample(config.palette, turn(turns / (2 * config.palette.size)))
                Frame.build { side, p ->
                    // Un tour complet à gauche, puis un tour complet à droite.
                    val place = clockwise(side, p) + if (both) side * Frame.RING else 0
                    scale(color, near(place - moved, length))
                }
            }
            Effect.FAN -> Frame.build { side, p ->
                sample(config.palette, turn(turns / 4) + clockwise(side, p) / 4f * wave(phase))
            }
            Effect.COLLISION -> {
                val last = if (both) 3 else 1
                val apart = abs(2 * phase - 1) // 0 au moment du choc
                val reached = last / 2f * (1 - apart)
                val flash = (1 - apart / 0.2f).coerceIn(0f, 1f)
                Frame.build { side, p ->
                    val column = (if (isRight(p)) 1 else 0) + if (both) side * 2 else 0
                    val light = add(
                        scale(config.palette[0], 1 - abs(column - reached) / 1.1f),
                        scale(config.palette[1], 1 - abs(last - column - reached) / 1.1f),
                    )
                    if (abs(column - last / 2f) < 1) blend(light, 0xFFFFFF, flash * 0.8f) else light
                }
            }
            Effect.KALEIDOSCOPE -> Frame.build { side, p ->
                // La même case des deux côtés, en miroir.
                val cell = (if (isRight(p) == (side == 1)) 1 else 0) + if (p == Frame.BL || p == Frame.BR) 2 else 0
                val color = sample(config.palette, turn(turns / 3) + 0.9f * noise(turns * 1.1, 260 + cell))
                scale(color, 0.35f + 0.65f * noise(turns * 1.6, 270 + cell))
            }
            Effect.SPIRAL -> {
                // 4 tours par cycle, de plus en plus serrés ; moins de 2 tours par seconde au plus vite.
                val cycle = turn(turns / 3)
                val color = sample(config.palette, turn(turns / 3))
                Frame.build { side, p ->
                    val behind = (4 * cycle * cycle * Frame.RING - clockwise(side, p)).mod(Frame.RING.toFloat())
                    // Le point, puis une traîne qui s'allonge avec la vitesse.
                    val tail = 1 + 1.6f * cycle
                    scale(color, maxOf(1 - behind / tail, behind - (Frame.RING - 1)))
                }
            }
            Effect.YOYO -> {
                fun ease(x: Float) = x * x * (3 - 2 * x)
                val low = if (phase < 0.28f) ease(phase / 0.28f) else 1 - ease((phase - 0.28f) / 0.72f)
                val color = sample(config.palette, turn(turns / config.palette.size))
                Frame.build { _, p -> scale(color, if (p == Frame.BL || p == Frame.BR) low else 1 - low) }
            }
            Effect.GEYSER -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                val pressure = if (phase < 0.5f) 0.08f + 0.72f * (phase * 2) * (phase * 2) else maxOf(0.08f, 0.8f - (phase - 0.5f) * 2.4f)
                val jet = if (phase < 0.5f) 0f else minOf((phase - 0.5f) / 0.1f, (1 - phase) / 0.4f)
                Frame.build { _, p ->
                    if (p == Frame.BL || p == Frame.BR) scale(color, pressure)
                    else scale(blend(color, 0xFFFFFF, 0.5f * jet * jet), jet)
                }
            }
            Effect.CARDS -> Frame.build { side, _ ->
                val t = turns / 2 + side * 0.5
                // La couleur change pendant que la carte est de profil, donc éteinte.
                val color = config.palette[(floor(t + 0.5).toLong() % config.palette.size).toInt()]
                scale(color, abs(turn(t) - 0.5f) / 0.16f)
            }
            Effect.SCALES -> Frame.build { side, p ->
                val row = if (p == Frame.BL || p == Frame.BR) 1 else 0
                val column = side * 2 + if (isRight(p)) 1 else 0
                val shine = wave(turn(turns - (column + row) * 0.19))
                val base = sample(config.palette, turn(turns / 7))
                val light = sample(config.palette, turn(turns / 7) + 1f / config.palette.size)
                blend(scale(base, 0.35f), light, shine * shine * shine)
            }
            Effect.FEATHER -> {
                val fall = turn(turns / 2)
                val last = if (both) 3 else 1
                val x = last * (0.5f + 0.5f * sin(2 * PI * turns).toFloat())
                // Apparaît en haut et disparaît en bas, sans à-coup.
                val shown = minOf(fall / 0.12f, (1 - fall) / 0.2f).coerceAtMost(1f)
                val color = sample(config.palette, turn(turns / (2 * config.palette.size)))
                Frame.build { side, p ->
                    val column = (if (isRight(p)) 1 else 0) + if (both) side * 2 else 0
                    val height = if (p == Frame.BL || p == Frame.BR) fall else 1 - fall
                    scale(color, shown * height * (1 - abs(column - x) / 1.5f).coerceAtLeast(0f))
                }
            }
            Effect.STAINED_GLASS -> Frame.build { side, p ->
                val n = side * Frame.RING + p
                val column = side * 2 + if (isRight(p)) 1 else 0
                val sun = wave(turn(turns / 2 - column * 0.15))
                scale(config.palette[n % config.palette.size], 0.15f + 0.65f * sun + 0.2f * noise(turns, 360 + n))
            }
            Effect.MIRAGE -> Frame(List(Frame.SIZE) {
                val color = sample(config.palette, turn(turns / 5) + 0.14f * noise(turns * 5, 280 + it))
                scale(color, 0.6f + 0.4f * noise(turns * 6, 290 + it))
            })
            Effect.OPAL -> Frame(List(Frame.SIZE) {
                val color = sample(config.palette, turn(turns / 6) + 0.7f * noise(turns * 0.8, 300 + it))
                blend(color, 0xFFFFFF, 0.1f + 0.45f * noise(turns * 1.3, 310 + it))
            })
            Effect.PULSAR -> {
                val color = sample(config.palette, turn(turns / config.palette.size))
                Frame.build { side, p ->
                    // L'impulsion part du centre de la console.
                    val outer = isRight(p) == (side == 1)
                    val age = phase - if (outer) 0.09f else 0f
                    val lit = if (age < 0) 0f else minOf(age / 0.08f, exp(-5 * (age - 0.08f)))
                    scale(color, 0.03f + 0.97f * lit)
                }
            }
            Effect.SILK -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                sample(config.palette, turn(turns / 4) + column * 0.11f + 0.06f * wave(phase))
            }
            Effect.EMBERS -> Frame(List(Frame.SIZE) {
                val heat = noise(turns * 0.9, 180 + it / Frame.RING) * 0.6f + noise(turns * 2.2, 190 + it) * 0.4f
                scale(along(config.palette, heat), 0.1f + 0.9f * heat * heat)
            })
            Effect.BUBBLES -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                val t = turns * 1.3 + column * 0.43
                val color = config.palette[mix(floor(t).toLong().toInt() * 4 + column + 60) % config.palette.size]
                val age = turn(t)
                if (p == Frame.BL || p == Frame.BR) scale(color, 0.7f * (1 - abs(age - 0.3f) / 0.3f))
                // En haut, la bulle gonfle puis éclate en s'éclaircissant.
                else {
                    val lit = if (age < 0.65f) (age - 0.35f) / 0.3f else (1 - age) / 0.35f
                    scale(blend(color, 0xFFFFFF, (1 - abs(age - 0.65f) / 0.15f).coerceIn(0f, 1f) * 0.6f), lit)
                }
            }
            Effect.PETALS -> {
                val color = sample(config.palette, turn(turns / (2 * config.palette.size)))
                val t = turn(turns / 2)
                Frame.build { side, p ->
                    val opened = (t * 8 - clockwise(side, p)).coerceIn(0f, 1f)
                    val faded = ((1 - t) / 0.35f).coerceIn(0f, 1f)
                    scale(color, 0.05f + 0.95f * opened * faded)
                }
            }
            Effect.JELLYFISH -> Frame.build { side, p ->
                val late = (if (p == Frame.BL || p == Frame.BR) 0.0 else 0.22) + side * 0.12
                val pulse = wave(turn(turns - late))
                scale(sample(config.palette, turn(turns / 4) + side * 0.2f), 0.12f + 0.88f * pulse * pulse)
            }
            Effect.NEBULA -> Frame(List(Frame.SIZE) {
                val mist = sample(config.palette, turn(turns / 5) + 0.8f * noise(turns * 0.7, 140 + it))
                val t = turns * 1.2 + it * 0.29
                val star = mix(floor(t).toLong().toInt() * Frame.SIZE + it + 700) % 4 == 0
                blend(scale(mist, 0.25f + 0.3f * noise(turns, 150 + it)), 0xFFFFFF, if (star) 0.85f * wave(turn(t)) else 0f)
            })
            Effect.CONFETTI -> Frame(List(Frame.SIZE) {
                val t = turns * 1.6 + it * 0.37
                val step = floor(t).toLong().toInt()
                fun color(at: Int) = config.palette[mix(at * Frame.SIZE + it + 300) % config.palette.size]
                blend(color(step), color(step + 1), ((turn(t) - 0.6f) / 0.4f).coerceIn(0f, 1f))
            })
            Effect.LAVA -> Frame(List(Frame.SIZE) {
                sample(config.palette, turn(turns / 4) + 0.9f * noise(turns * 0.9, 80 + it / 2) + 0.25f * noise(turns * 1.3, 90 + it))
            })
            Effect.FIREFLIES -> Frame(List(Frame.SIZE) {
                val t = turns * 1.3 + it * 0.41
                val hash = mix(floor(t).toLong().toInt() * Frame.SIZE + it + 500)
                // Environ une lueur sur deux s'allume.
                if (hash % 2 == 0) 0 else scale(config.palette[hash / 2 % config.palette.size], wave(turn(t)))
            })
            Effect.TIDE -> {
                val level = 0.15f + 1.85f * wave(phase)
                val color = sample(config.palette, turn(turns / config.palette.size))
                val foam = sample(config.palette, turn(turns / config.palette.size) + 1f / config.palette.size)
                Frame.build { _, p ->
                    if (p == Frame.BL || p == Frame.BR) scale(color, 0.1f + 0.9f * level.coerceAtMost(1f)) else scale(foam, level - 1)
                }
            }
            Effect.PAINT -> Frame.build { side, _ ->
                val press = input.last[side]
                if (press == null) scale(config.palette[0], 0.25f)
                else blend(colorOf(press, config), 0xFFFFFF, 0.6f * fade(press, timeMs, 450))
            }
            Effect.ECHO -> Frame.build { side, p ->
                sum(input.presses) { press ->
                    val length = period / 9
                    val own = press.button.side == side
                    val color = colorOf(press, config)
                    if (own) scale(color, fade(press, timeMs, length))
                    // L'écho part un peu plus tard, d'abord du côté de l'autre anneau.
                    else {
                        val inner = isRight(p) == (side == 0)
                        val late = length / 4 + if (inner) 0 else length / 6
                        val age = timeMs - press.timeMs - late
                        if (age < 0) 0 else scale(color, 0.5f * fade(press.copy(timeMs = press.timeMs + late), timeMs, length))
                    }
                }
            }
            Effect.TILT -> Frame.build { side, _ ->
                val tilt = input.sticks[side].tilt
                scale(along(config.palette, tilt), 0.25f + 0.75f * tilt)
            }
            Effect.PRISM -> rainbow(0f).let { Frame(it, it) }
            Effect.STORM -> Frame.build { side, p ->
                val cloud = scale(0x1830FF, 0.1f + 0.35f * noise(turns * 2, 120 + side * Frame.RING + p))
                // Au plus un éclair toutes les 4 s par anneau, quelle que soit la vitesse.
                val t = timeMs / 4000.0 + side * 0.45
                val hash = mix(floor(t).toLong().toInt() * 2 + side + 900)
                val age = turn(t) * 4000
                val flash = if (hash % 5 < 3) minOf(age / 90, 1 - (age - 90) / 600).coerceIn(0f, 1f) else 0f
                blend(cloud, 0xE0E8FF, flash * flash)
            }
            Effect.OCEAN -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                val swell = 0.6f * wave(turn(turns - column * 0.17)) + 0.4f * noise(turns * 1.5, 160 + side * Frame.RING + p)
                val top = p == Frame.TL || p == Frame.TR
                val water = scale(hsv(225f - 45f * swell, 1f, 1f), 0.25f + 0.75f * swell)
                blend(water, 0xE0FFFF, if (top) ((swell - 0.65f) * 2.2f).coerceIn(0f, 0.8f) else 0f)
            }
            Effect.SUNSET -> Frame.build { _, p ->
                // Le haut du ciel est en avance sur l'horizon.
                sample(SKY, turn(turns / 4) + if (p == Frame.TL || p == Frame.TR) 0.1f else 0f)
            }
            Effect.MATRIX -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                val age = turn(turns * 1.5 + mix(column + 30) % 100 / 100.0) - if (p == Frame.BL || p == Frame.BR) 0.28f else 0.02f
                val lit = if (age < 0) 0f else minOf(age / 0.1f, 1 - (age - 0.1f) / 0.55f).coerceIn(0f, 1f)
                scale(blend(0x00FF30, 0xC0FFD0, ((lit - 0.7f) * 2).coerceIn(0f, 1f)), 0.04f + 0.96f * lit * lit)
            }
            Effect.LIGHTHOUSE -> {
                val length = if (both) Frame.SIZE else Frame.RING
                val position = (if (both) turn(turns / 2) else phase) * length
                Frame.build { side, p ->
                    val place = if (both) EIGHT[side][p] else clockwise(side, p)
                    val distance = (place - position).mod(length.toFloat()).let { minOf(it, length - it) }
                    blend(0x000818, 0xFFF0C0, (1 - distance / 1.6f).coerceIn(0f, 1f))
                }
            }
            Effect.FOREST -> Frame(List(Frame.SIZE) {
                val leaves = hsv(95f + 45f * noise(turns, 210 + it), 1f, 0.25f + 0.35f * noise(turns * 1.4, 220 + it))
                val sun = ((noise(turns * 1.7, 230 + it) - 0.6f) * 2.5f).coerceIn(0f, 1f)
                blend(leaves, 0xFFD040, sun)
            })
            Effect.CHRISTMAS -> Frame(List(Frame.SIZE) {
                // Rouge et vert s'échangent ; une étincelle dorée passe de temps en temps.
                val swap = ((wave(turn(turns / 2)) - 0.3f) / 0.4f).coerceIn(0f, 1f)
                val base = blend(0xFF0000, 0x00C020, if (it % 2 == 0) swap else 1 - swap)
                val t = turns * 1.2 + it * 0.31
                val star = mix(floor(t).toLong().toInt() * Frame.SIZE + it + 1100) % 4 == 0
                blend(scale(base, 0.8f), 0xFFD060, if (star) wave(turn(t)) else 0f)
            })
            Effect.HALLOWEEN -> Frame.build { side, p ->
                val n = side * Frame.RING + p
                if (p == Frame.BL || p == Frame.BR) scale(0xFF5000, 0.45f + 0.55f * noise(turns * 8, 240 + n))
                else scale(0x8000FF, 0.15f + 0.65f * noise(turns * 1.3, 250 + n))
            }
            Effect.SNOW -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                val center = if (p == Frame.BL || p == Frame.BR) 0.66f else 0.32f
                val flake = (1 - abs(turn(turns * 0.9 + mix(column + 50) % 100 / 100.0) - center) / 0.32f).coerceIn(0f, 1f)
                blend(0x04081C, 0xE8F4FF, flake * flake)
            }
            Effect.AQUARIUM -> {
                val length = if (both) Frame.SIZE else Frame.RING
                Frame.build { side, p ->
                    val place = if (both) EIGHT[side][p] else clockwise(side, p)
                    val water = hsv(185f + 30f * noise(turns, 320 + side * Frame.RING + p), 1f, 0.3f + 0.2f * noise(turns * 1.5, 330 + side * Frame.RING + p))
                    // Ils nagent en sens inverse, à des allures différentes.
                    val first = blend(water, 0xFF6000, near(place - turn(turns / 3) * length, length))
                    blend(first, 0xFFD800, near(place + turn(turns / 4) * length, length))
                }
            }
            Effect.GOLD -> Frame(List(Frame.SIZE) {
                val shine = noise(turns * 2, 340 + it)
                scale(blend(0xFF8000, 0xFFE8A0, shine * shine), 0.4f + 0.6f * shine)
            })
            Effect.HOLOGRAM -> Frame.build { side, p ->
                val row = if (p == Frame.BL || p == Frame.BR) 1 else 0
                val color = blend(0x00E0FF, 0xFF20C0, wave(turn(turns / 2 - row * 0.25 - side * 0.12)))
                scale(color, 0.35f + 0.4f * wave(turn(turns - row * 0.3)) + 0.25f * noise(turns * 9, 350 + side * Frame.RING + p))
            }
            Effect.GOBBLER -> {
                val length = if (both) Frame.SIZE else Frame.RING
                val head = (if (both) turn(turns / 2) else phase) * length
                Frame.build { side, p ->
                    val place = if (both) EIGHT[side][p] else clockwise(side, p)
                    val spacing = length / Frame.SIZE.toFloat()
                    sum(GOBBLER.size) { i ->
                        val behind = if (i == 0) 0f else (i + 1) * spacing
                        scale(GOBBLER[i], near(place - head + behind, length))
                    }
                }
            }
            Effect.CANDY -> Frame.build { side, p ->
                val place = (clockwise(side, p) - turn(turns / 2) * Frame.RING).mod(2f)
                blend(0xFF0010, 0xFFF0F0, 1 - abs(place - 1))
            }
            Effect.TRAFFIC -> {
                val t = turn(turns / 3)
                fun into(from: Int, to: Int, at: Float) = blend(from, to, ((t - at) / 0.04f).coerceIn(0f, 1f))
                val color = when {
                    t < 0.45f -> into(0xFF0000, 0x00FF30, 0f)
                    t < 0.6f -> into(0x00FF30, 0xFF8000, 0.45f)
                    else -> into(0xFF8000, 0xFF0000, 0.6f)
                }
                Frame(color, color)
            }
            Effect.TOXIC -> Frame(List(Frame.SIZE) {
                val leak = noise(turns * 1.2, 370 + it)
                val buzz = noise(turns * 7, 380 + it / Frame.RING)
                scale(blend(0x20FF00, 0xD0FF00, leak), 0.25f + 0.5f * leak + 0.25f * buzz)
            })
            Effect.SIREN -> Frame.build { side, p ->
                val first = if (both) side == 0 else !isRight(p)
                val level = wave(phase).let { if (first) it else 1 - it }
                scale(if (first) 0xFF0000 else 0x0030FF, level * level)
            }
            Effect.DIRECTION -> Frame.build { side, p -> direction(config, input.sticks[side], p) }
            Effect.DUO -> Frame.build { side, p ->
                val press = sum(input.presses) {
                    if (hits(it, side, p)) scale(config.palette.last(), fade(it, timeMs, period / 9)) else 0
                }
                add(direction(config, input.sticks[side], p), press)
            }
            Effect.TWINS -> Frame.build { _, p ->
                sum(2) { i ->
                    val stick = input.sticks[i]
                    scale(config.palette[i], 0.06f + 0.94f * stick.tilt * toward(stick, p))
                }
            }
            Effect.SHOCKWAVE -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                sum(input.presses) { press ->
                    val distance = if (press.button.side == 0) column else 3 - column
                    val front = (timeMs - press.timeMs).coerceAtLeast(0).toFloat() / (period / 30)
                    scale(colorOf(press, config), (1 - abs(front - distance) / 1.2f) * (1 - distance * 0.15f))
                }
            }
            Effect.TRAIL -> Frame.build { side, p ->
                val now = input.sticks[side].let { it.tilt * toward(it, p) }
                val trace = input.trail[side * Frame.RING + p]?.let { fade(it, timeMs, period / 5) } ?: 0f
                // La trace glisse de la 2e couleur vers la 1re en s'éteignant.
                val level = maxOf(now, trace)
                scale(blend(config.palette[0], config.palette[1], level), 0.06f + 0.94f * level)
            }
            Effect.SONAR -> Frame.build { side, p ->
                val column = side * 2 + if (isRight(p)) 1 else 0
                sum(input.presses) { press ->
                    val distance = if (press.button.side == 0) column else 3 - column
                    val front = (timeMs - press.timeMs).coerceAtLeast(0).toFloat() / (period / 24)
                    val away = 1 - abs(front - distance) / 1.1f
                    val back = 0.45f * (1 - abs(front - (7 - distance)) / 1.1f)
                    scale(colorOf(press, config), maxOf(away, back))
                }
            }
            Effect.PILOT -> Frame.build { _, p ->
                // Chaque gâchette remplit les anneaux de bas en haut.
                val row = if (p == Frame.BL || p == Frame.BR) 0 else 1
                fun lit(amount: Float) = 0.04f + 0.96f * (amount * 2 - row).coerceIn(0f, 1f)
                add(scale(0xFF0000, lit(input.triggers[0])), scale(0x00FF20, lit(input.triggers[1])))
            }
            Effect.TUG -> {
                val pull = List(2) { side ->
                    input.presses.filter { it.button.side == side }.map { (1 - (timeMs - it.timeMs) / 2400f).coerceIn(0f, 1f) }.sum()
                }
                // Les sticks tirent aussi ; au repos, les deux côtés sont à égalité.
                val left = pull[0] + input.sticks[0].tilt + 0.3f
                val right = pull[1] + input.sticks[1].tilt + 0.3f
                Frame.build { side, _ ->
                    val share = (if (side == 0) left else right) / (left + right)
                    scale(config.palette[side], 0.05f + 0.95f * share * share)
                }
            }
            Effect.MEMORY -> Frame.build { side, p ->
                val rank = clockwise(side, p)
                val button = input.history[side].getOrNull(rank)
                if (button == null) scale(config.palette[0], 0.05f)
                else scale(config.palette[button.ordinal % config.palette.size], 1 - rank * 0.22f)
            }
            Effect.SHADOW -> Frame.build { side, p ->
                val stick = input.sticks[side]
                blend(config.palette[0], scale(config.palette[1], 0.06f), stick.tilt * toward(stick, p))
            }
            Effect.CHARGE -> Frame.build { side, p ->
                val amount = input.triggers[side]
                // Le crépitement grandit avec la pression.
                val crackle = 1 - 0.35f * amount * noise(timeMs / 120.0, 200 + side * Frame.RING + p)
                scale(along(config.palette, amount), (0.1f + 0.9f * amount) * crackle)
            }
            Effect.PIANO -> Frame.build { side, _ ->
                sum(input.presses) { press ->
                    if (press.button.side != side) 0
                    else scale(hsv(press.button.ordinal * 360f / Button.entries.size, 1f, 1f), fade(press, timeMs, period / 5))
                }
            }
            Effect.COMBO -> {
                val counts = List(2) { side ->
                    // Un appui compte 1,2 s, puis s'efface.
                    input.presses.filter { it.button.side == side }
                        .map { (1 - (timeMs - it.timeMs - 1200) / 900f).coerceIn(0f, 1f) }.sum()
                }
                Frame.build { side, p ->
                    val count = counts[side]
                    val color = along(config.palette, (count / Frame.RING).coerceAtMost(1f))
                    scale(color, 0.06f + 0.94f * (count - clockwise(side, p)).coerceIn(0f, 1f))
                }
            }
            Effect.FIREWORK -> Frame.build { side, p ->
                sum(input.presses) { press ->
                    val age = (timeMs - press.timeMs).coerceAtLeast(0).toFloat() / (period / 5)
                    if (press.button.side != side || age >= 1) 0
                    else if (hits(press, side, p)) blend(colorOf(press, config), 0xFFFFFF, (1 - age * 4).coerceIn(0f, 1f)).let { scale(it, (1 - age) * (1 - age)) }
                    // Les autres LED s'allument ensuite, dans la couleur suivante.
                    else scale(config.palette[(press.button.ordinal + 1) % config.palette.size], minOf(age / 0.2f, (1 - age) / 0.8f) * 0.7f)
                }
            }
            Effect.WHEEL -> Frame.build { side, _ ->
                val stick = input.sticks[side]
                val angle = Math.toDegrees(atan2(stick.x, -stick.y).toDouble()).toFloat() // haut = rouge
                blend(0x1C1C1C, hsv(angle, 1f, 1f), stick.tilt)
            }
            Effect.IMPACT -> Frame.build { side, p ->
                sum(input.presses) { press ->
                    if (hits(press, side, p)) scale(colorOf(press, config), fade(press, timeMs, period / 9)) else 0
                }
            }
            Effect.RICOCHET -> Frame.build { side, p ->
                sum(input.presses) { press ->
                    val age = (timeMs - press.timeMs).coerceAtLeast(0).toFloat() / (period / 6)
                    if (press.button.side != side || age >= 1) 0
                    // Un tour et demi, en faiblissant.
                    else scale(colorOf(press, config), near(clockwise(side, p) - age * 6, Frame.RING) * (1 - age))
                }
            }
            Effect.TRIGGERS -> Frame.build { side, p ->
                val amount = input.triggers[side]
                val lit = (amount * 4 - clockwise(side, p)).coerceIn(0f, 1f)
                val color = blend(config.palette.first(), config.palette.last(), amount)
                scale(color, 0.06f + 0.94f * lit)
            }
            Effect.ENERGY -> {
                val energy = input.energyAt(timeMs, period / 4.5f)
                val color = along(config.palette, energy)
                Frame(List(Frame.SIZE) { scale(color, 0.2f + energy * (0.55f + 0.25f * noise(timeMs / 110.0, 60 + it))) })
            }
            Effect.ORBIT -> {
                val position = turn(turns / config.palette.size)
                val first = sample(config.palette, position)
                val second = sample(config.palette, position + 1f / config.palette.size)
                Frame.build { side, p ->
                    val ahead = turn(clockwise(side, p) / 4.0 - phase)
                    val toFirst = minOf(ahead, 1 - ahead)
                    if (toFirst < 0.25f) scale(first, 1 - toFirst * 4) else scale(second, toFirst * 4 - 1)
                }
            }
            Effect.FILL -> {
                val n = config.palette.size
                val index = (floor(turns).toLong() % n).toInt()
                Frame.build { side, p ->
                    // Les 4 LED se remplissent, puis la couleur tient un instant.
                    val amount = (phase * 5 - clockwise(side, p)).coerceIn(0f, 1f)
                    blend(config.palette[index], config.palette[(index + 1) % n], amount)
                }
            }
            Effect.ALTERNATE -> {
                val position = turn(turns / config.palette.size)
                val a = sample(config.palette, position)
                val b = sample(config.palette, position + 1f / config.palette.size)
                Frame.build { _, p -> if (p % 2 == 0) blend(a, b, wave(phase)) else blend(b, a, wave(phase)) }
            }
            Effect.AURORA -> Frame(List(Frame.SIZE) {
                val color = sample(config.palette, turn(turns / 2) + 0.6f * noise(turns * 1.5, it))
                scale(color, 0.25f + 0.75f * noise(turns * 2, 20 + it))
            })
            Effect.CYCLE -> palette(0f).let { Frame(it, it) }
            Effect.PINGPONG -> {
                val position = wave(phase)
                val color = sample(config.palette, turn(turns / config.palette.size))
                val start = scale(color, (1 - position) * (1 - position))
                val end = scale(color, position * position)
                Frame.build { side, p -> if (if (both) side == 1 else isRight(p)) end else start }
            }
            Effect.SPARKLE -> Frame(List(Frame.SIZE) { sparkle(config.palette, turns * 4, it) })
            Effect.RAINBOW -> Frame.build { side, p -> rainbow(-clockwise(side, p) / 4f) }
            Effect.FIRE -> Frame.build { side, p ->
                val bottom = p == Frame.BL || p == Frame.BR
                val flicker = noise(turns * 14, 40 + side * Frame.RING + p)
                val heat = if (bottom) 0.6f + 0.4f * flicker else 0.1f + 0.7f * flicker
                hsv(4f + 30f * heat, 1f, heat)
            }
            Effect.GAUGE -> {
                val level = battery.coerceIn(0, 100)
                val color = hsv(level * 1.2f, 1f, 1f)
                Frame.build { side, p -> scale(color, level / 25f - clockwise(side, p)) }
            }
            Effect.BATTERY -> hsv(battery.coerceIn(0, 100) * 1.2f, 1f, 1f).let { Frame(it, it) }
        }
    }

    private fun isRight(position: Int) = position == Frame.TR || position == Frame.BR

    /** Rang dans le sens de rotation : horaire à gauche, antihoraire à droite, en miroir. */
    private fun clockwise(side: Int, position: Int) =
        if (side == 0) position else Frame.RING - 1 - position

    /** Partie décimale, toujours entre 0 inclus et 1 exclu. */
    private fun turn(x: Double) = (x - floor(x)).toFloat().coerceAtMost(0.999999f)

    private fun wave(phase: Float) = ((1 - cos(2 * PI * phase)) / 2).toFloat()

    /** Rang de chaque LED sur un huit : anneau gauche, traversée, anneau droit, retour. */
    private val EIGHT = listOf(listOf(1, 0, 3, 2), listOf(4, 5, 6, 7))

    /** LED de gauche à droite en passant par le bas. */
    private val SWING = listOf(Frame.TL, Frame.BL, Frame.BR, Frame.TR)

    /** LED sautées en diagonale, puis par le côté. */
    private val ZIGZAG = listOf(Frame.TL, Frame.BR, Frame.TR, Frame.BL)

    private val SKY = listOf(0xFFB040, 0xFF5A10, 0xE01860, 0x5010B0, 0x0A1470, 0x5010B0, 0xE01860, 0xFF5A10)

    /** Le glouton, puis les fantômes qui le suivent. */
    private val GOBBLER = listOf(0xFFD000, 0xFF0000, 0xFF50A0, 0x00C0FF)

    /** 1 quand le point est sur la LED, 0 à une LED de distance, sur une boucle de [length] LED. */
    private fun near(distance: Float, length: Int): Float {
        val d = ((distance % length) + length) % length
        return (1 - minOf(d, length - d)).coerceAtLeast(0f)
    }

    /** Allumé un peu plus de la moitié du temps, avec des bords adoucis. */
    private fun blink(phase: Float): Float {
        val edge = 0.14f
        return minOf(phase / edge, (0.62f - phase) / edge).coerceIn(0f, 1f)
    }

    /** À quel point le stick pointe vers la LED ; vers le haut, les deux LED du haut sont à 1. */
    internal fun toward(stick: Stick, position: Int): Float {
        val length = hypot(stick.x, stick.y)
        if (length == 0f) return 0f
        val x = if (isRight(position)) stick.x else -stick.x
        val y = if (position == Frame.BL || position == Frame.BR) stick.y else -stick.y
        return ((x + y) / length).coerceIn(0f, 1f)
    }

    private fun direction(config: LedConfig, stick: Stick, position: Int) =
        blend(scale(config.palette[0], 0.12f), config.palette[1], stick.tilt * toward(stick, position))

    private fun hits(press: Press, side: Int, position: Int) =
        press.button.side == side && (press.button.leds.isEmpty() || position in press.button.leds)

    /** Couleur au point [amount] (0 à 1) d'une palette qui ne boucle pas. */
    private fun along(palette: List<Int>, amount: Float): Int {
        val place = amount * (palette.size - 1)
        val i = place.toInt().coerceAtMost(palette.size - 2)
        return blend(palette[i], palette[i + 1], place - i)
    }

    private fun colorOf(press: Press, config: LedConfig) = config.palette[press.button.ordinal % config.palette.size]

    private fun fade(press: Press, timeMs: Long, lengthMs: Long) = fade(press.timeMs, timeMs, lengthMs)

    private fun fade(since: Long, timeMs: Long, lengthMs: Long): Float {
        val left = 1 - (timeMs - since).coerceAtLeast(0).toFloat() / lengthMs
        return if (left <= 0) 0f else left * left
    }

    /** Additionne des lumières, comme le feraient des LED superposées. */
    private inline fun sum(count: Int, color: (Int) -> Int): Int {
        var total = 0
        for (i in 0 until count) total = add(total, color(i))
        return total
    }

    private inline fun <T> sum(items: List<T>, color: (T) -> Int): Int = sum(items.size) { color(items[it]) }

    private fun add(a: Int, b: Int): Int {
        fun channel(shift: Int) = minOf(255, ((a shr shift) and 0xFF) + ((b shr shift) and 0xFF)) shl shift
        return channel(16) or channel(8) or channel(0)
    }

    /** Deux pulsations rapprochées, la seconde plus faible, puis un repos. */
    private fun heartbeat(phase: Float): Float {
        fun pulse(center: Float, width: Float) = (1 - abs(phase - center) / width).coerceAtLeast(0f)
        val beat = maxOf(pulse(0.15f, 0.13f), 0.6f * pulse(0.42f, 0.16f))
        return 0.08f + 0.92f * beat * beat * (3 - 2 * beat)
    }

    /** Bruit continu entre 0 et 1, différent pour chaque [seed]. */
    private fun noise(x: Double, seed: Int): Float {
        val step = floor(x)
        val t = (x - step).toFloat()
        fun value(offset: Int) = mix((step.toLong() + offset).toInt() * 101 + seed) % 1000 / 999f
        return value(0) + (value(1) - value(0)) * t * t * (3 - 2 * t)
    }

    private fun sparkle(palette: List<Int>, time: Double, zone: Int): Int {
        val t = time + zone * 0.37
        val step = floor(t)
        val hash = mix((step.toLong() * Frame.SIZE + zone).toInt())
        if (hash % 4 == 0) return 0 // un éclat sur quatre est sauté
        val fade = (1 - (t - step)).toFloat()
        return scale(palette[(hash / 4) % palette.size], fade * fade)
    }

    /** Hachage d'entier (finaliseur de MurmurHash3), toujours positif. */
    private fun mix(seed: Int): Int {
        var h = seed
        h = (h xor (h ushr 16)) * -0x7a143595
        h = (h xor (h ushr 13)) * -0x3d4d51cb
        return (h xor (h ushr 16)) and Int.MAX_VALUE
    }

    /** Couleur à la position [position] (un tour = 1) d'une palette qui boucle. */
    fun sample(palette: List<Int>, position: Float): Int {
        val p = (position - floor(position)) * palette.size
        val i = p.toInt().coerceAtMost(palette.size - 1)
        return blend(palette[i], palette[(i + 1) % palette.size], p - i)
    }

    fun blend(from: Int, to: Int, amount: Float): Int {
        fun channel(shift: Int): Int {
            val a = (from shr shift) and 0xFF
            val b = (to shr shift) and 0xFF
            return (a + (b - a) * amount).roundToInt() shl shift
        }
        return channel(16) or channel(8) or channel(0)
    }

    /** Repli quand les LED ne sont pas commandées une à une : une seule couleur par anneau. */
    fun single(frame: Frame) = Frame(frame.leds[0], frame.leds[Frame.RING])

    /** De 12 s (lent) à 1,5 s (rapide) par cycle. */
    fun periodMs(speed: Float): Long = (12_000 - 10_500 * speed.coerceIn(0f, 1f)).toLong()

    fun scale(color: Int, factor: Float): Int = blend(0, color, factor.coerceIn(0f, 1f))

    fun hsv(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f / 60f
        val c = value * saturation
        val x = c * (1 - abs(h % 2 - 1))
        val m = value - c
        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(c, x, 0f)
            1 -> Triple(x, c, 0f)
            2 -> Triple(0f, c, x)
            3 -> Triple(0f, x, c)
            4 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun channel(v: Float) = ((v + m) * 255).roundToInt()
        return (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }

    /**
     * Couleur à envoyer aux LED pour qu'elle ressemble à [color] vue sur un écran. Un écran affaiblit les
     * petites valeurs (gamma), pas une LED : sans correction, l'or paraît blanc et le vert turquoise.
     * La composante la plus forte ne change pas : la luminosité et les fondus restent les mêmes.
     */
    fun ledColor(color: Int): Int {
        val channels = intArrayOf(color shr 16 and 0xFF, color shr 8 and 0xFF, color and 0xFF)
        val max = channels.max()
        if (max == 0) return 0
        return channels.fold(0) { result, c -> (result shl 8) or (max * (c.toFloat() / max).pow(GAMMA)).roundToInt() }
    }

    private const val GAMMA = 2.2f

    /** Valeur attendue par le pilote AYN, qui colore tout l'anneau : « 1-R:V:B ». */
    fun driverValue(color: Int): String =
        "1-${(color shr 16) and 0xFF}:${(color shr 8) and 0xFF}:${color and 0xFF}"
}
