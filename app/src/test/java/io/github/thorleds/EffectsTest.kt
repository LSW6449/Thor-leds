package io.github.thorleds

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer

class EffectsTest {
    private val zones = Frame(listOf(0xFF8000, 0x00FF00, 0x0000FF, 0xFFFFFF, 0x10, 0x20, 0x30, 0x40))
    private val red = 0xFF0000
    private val blue = 0x0000FF
    private val base = LedConfig(zones = zones, palette = listOf(red, blue), brightness = 1f, speed = 0f)
    private fun at(effect: Effect, t: Long, c: LedConfig = base, screen: Frame? = null) =
        Effects.frame(c.copy(effect = effect), t, 50, screen)

    @Test fun driverFormat() = assertEquals("1-255:128:0", Effects.driverValue(0xFF8000))

    /** Haut = rouge, bas = bleu : vérifie le câblage croisé des deux puces et l'ordre R, V, B. */
    @Test fun channelsFollowTheThorWiring() {
        val f = Frame.build { _, p -> if (p == Frame.TL || p == Frame.TR) red else blue }
        val r = listOf(255, 0, 0); val b = listOf(0, 0, 255)
        val bytes = Channels.encode(f).map { it.toInt() and 0xFF }
        assertEquals(r + b + b + r, bytes.take(12)) // TL, BL, BR, TR
        assertEquals(b + r + r + b, bytes.drop(12)) // BL, TL, TR, BR
    }

    @Test fun staticKeepsEveryLed() {
        assertEquals(zones, at(Effect.STATIC, 5))
        assertEquals(0x804000, at(Effect.STATIC, 5, base.copy(brightness = 0.5f)).leds[0])
    }

    @Test fun breathingGoesFromBlackToFullAndBack() {
        assertEquals(Frame(0, 0), at(Effect.BREATHING, 0))
        assertEquals(zones, at(Effect.BREATHING, 6_000))
        assertEquals(Frame(0, 0), at(Effect.BREATHING, 12_000))
    }

    @Test fun swirlTurnsByOneLedPerQuarterTurn() {
        val four = base.copy(palette = listOf(1, 2, 3, 4).map { it * 0x10 })
        val start = at(Effect.SWIRL, 0, four)
        val next = at(Effect.SWIRL, 3_000, four)
        assertEquals(4, start.ring(0).toSet().size)
        assertEquals(listOf(3, 0, 1, 2).map { start.ring(0)[it] }, next.ring(0)) // horaire
        assertEquals(listOf(1, 2, 3, 0).map { start.ring(1)[it] }, next.ring(1)) // antihoraire
    }

    @Test fun cometHeadMovesClockwiseWithATail() {
        fun level(t: Long) = at(Effect.COMET, t, base.copy(palette = listOf(blue, blue))).ring(0)
        assertEquals(255, level(0)[Frame.TL])
        assertEquals(255, level(3_000)[Frame.TR])
        assertTrue(level(3_000)[Frame.TL] in 1..254)
        assertTrue(level(3_000)[Frame.BR] < level(3_000)[Frame.TL])
    }

    @Test fun pingPongMovesFromLeftToRight() {
        assertEquals(Frame(red, 0), at(Effect.PINGPONG, 0))
        assertEquals(0, at(Effect.PINGPONG, 6_000).leds[0])
        val one = at(Effect.PINGPONG, 0, base.copy(rings = Rings.LEFT)).ring(0)
        assertEquals(listOf(red, 0, 0, red), one)
    }

    @Test fun singleRingLeavesTheOtherFixed() {
        for (e in Effect.entries.filter { it.perRing }) {
            assertEquals(e.name, zones.ring(1), at(e, 1234, base.copy(rings = Rings.LEFT)).ring(1))
            assertEquals(e.name, zones.ring(0), at(e, 1234, base.copy(rings = Rings.RIGHT)).ring(0))
        }
    }

    @Test fun everyEffectStaysInRangeOverTime() {
        for (e in Effect.entries) for (size in Palettes.MIN..Palettes.MAX) for (t in 0L..40_000L step 37) {
            val f = at(e, 900_000_000L + t, base.copy(palette = List(size) { 0xFFFFFF }, speed = 1f))
            assertTrue("$e $f", f.leds.all { it in 0..0xFFFFFF })
        }
    }

    @Test fun sparkleVaries() =
        assertTrue((0L..20_000L step 500).map { at(Effect.SPARKLE, it) }.toSet().size > 20)

    @Test fun screenFallsBackToFixedColors() {
        assertEquals(zones, at(Effect.SCREEN, 0))
        assertEquals(Frame(1, 2), at(Effect.SCREEN, 0, screen = Frame(1, 2)))
    }

    @Test fun batteryIsYellowAtHalf() = assertEquals(Frame(0xFFFF00, 0xFFFF00), at(Effect.BATTERY, 0))

    @Test fun orbitKeepsTwoOppositePoints() {
        val ring = at(Effect.ORBIT, 0).ring(0)
        assertEquals(listOf(red, 0, blue, 0), ring)
    }

    @Test fun fillLightsLedsInOrderThenHolds() {
        assertEquals(List(4) { red }, at(Effect.FILL, 0).ring(0))
        assertEquals(listOf(blue, blue, red, red), at(Effect.FILL, 4_800).ring(0))
        assertEquals(List(4) { blue }, at(Effect.FILL, 11_000).ring(0))
        assertEquals(List(4) { blue }, at(Effect.FILL, 12_000).ring(0)) // pas de saut au tour suivant
    }

    @Test fun alternateSwapsDiagonals() = assertEquals(listOf(red, blue, red, blue), at(Effect.ALTERNATE, 0).ring(0))

    @Test fun gaugeLightsHalfTheRingAtHalfBattery() =
        assertEquals(listOf(0xFFFF00, 0xFFFF00, 0, 0), at(Effect.GAUGE, 0).ring(0))

    /** À vitesse maximale, aucune LED ne saute brutalement d'une image (40 ms) à l'autre. */
    @Test fun newEffectsAreSmooth() {
        val c = base.copy(speed = 1f, zones = Frame.build { s, p -> if ((s + p) % 2 == 0) 0xFFFFFF else 0x0000FF })
        for (e in listOf(Effect.HEARTBEAT, Effect.CANDLE, Effect.ORBIT, Effect.FILL, Effect.ALTERNATE, Effect.AURORA, Effect.FIRE, Effect.POINTS, Effect.INFINITY, Effect.CROSS, Effect.GARLAND, Effect.RELAY, Effect.SHINE, Effect.SNAKE, Effect.HOURGLASS, Effect.RAIN, Effect.PENDULUM, Effect.GEARS, Effect.ECLIPSE, Effect.LAVA, Effect.FIREFLIES, Effect.TIDE, Effect.PRISM, Effect.STORM, Effect.SIREN, Effect.SPIN, Effect.SWAP, Effect.SCAN, Effect.ZIGZAG, Effect.CHASE, Effect.BOUNCE, Effect.DOORS, Effect.JELLYFISH, Effect.NEBULA, Effect.CONFETTI, Effect.OCEAN, Effect.SUNSET, Effect.MATRIX, Effect.SWELL, Effect.NIGHTLIGHT, Effect.WINDMILL, Effect.TORNADO, Effect.DOMINO, Effect.BEAMS, Effect.HELIX, Effect.SILK, Effect.EMBERS, Effect.BUBBLES, Effect.PETALS, Effect.LIGHTHOUSE, Effect.FOREST, Effect.CHRISTMAS, Effect.HALLOWEEN, Effect.DRIFT, Effect.WINK, Effect.STEPS, Effect.BATON, Effect.FAN, Effect.COLLISION, Effect.KALEIDOSCOPE, Effect.MIRAGE, Effect.OPAL, Effect.PULSAR, Effect.SNOW, Effect.AQUARIUM, Effect.GOLD, Effect.HOLOGRAM, Effect.GOBBLER, Effect.CRESCENDO, Effect.PATROL, Effect.SPIRAL, Effect.YOYO, Effect.GEYSER, Effect.CARDS, Effect.SCALES, Effect.FEATHER, Effect.STAINED_GLASS, Effect.CANDY, Effect.TRAFFIC, Effect.TOXIC)) {
            var worst = 0
            val seen = mutableSetOf<Frame>()
            for (t in 0L..30_000L step 40) {
                val a = at(e, t, c); val b = at(e, t + 40, c)
                seen += a
                a.leds.zip(b.leds).forEach { (x, y) ->
                    for (s in listOf(0, 8, 16)) worst = maxOf(worst, kotlin.math.abs(((x shr s) and 255) - ((y shr s) and 255)))
                }
            }
            assertTrue("$e saute de $worst", worst < 200)
            assertTrue("$e immobile", seen.size > 10)
            println("$e écart max $worst")
        }
    }

    private val four = listOf(0xFF0000, 0x00FF00, 0x0000FF, 0xFFFFFF)

    @Test fun pointsTurnTogether() {
        val c = base.copy(palette = four, points = 3)
        assertEquals(listOf(four[0], four[1], four[2], 0), at(Effect.POINTS, 0, c).ring(0))
        assertEquals(listOf(0, four[0], four[1], four[2]), at(Effect.POINTS, 3_000, c).ring(0))
        assertEquals(listOf(four[0], 0, four[1], 0), at(Effect.POINTS, 0, c.copy(points = 2)).ring(0))
    }

    @Test fun blinkingPointsStayInPlace() {
        val c = base.copy(palette = four, points = 4, motion = Motion.BLINK)
        val seen = (0L until 6_000 step 50).map { at(Effect.POINTS, it, c).ring(0) }
        for (i in 0..3) assertEquals(setOf(true, false), seen.map { it[i] == four[i] }.toSet())
        assertTrue(seen.any { it[0] == 0 })
    }

    @Test fun infinityVisitsEveryLedOnce() {
        val c = base.copy(points = 1)
        val visited = (0 until 8).map { at(Effect.INFINITY, it * 3_000L, c).leds.indexOf(red) }
        assertEquals((0..7).toSet(), visited.toSet())
        // Traversée du huit : bas droit à gauche, puis haut gauche à droite.
        assertEquals(listOf(Frame.BR, 4 + Frame.TL), visited.subList(3, 5))
    }

    private fun state(lx: Int = 0, ly: Int = 0, lt: Int = 0, buttons: Int = 0) =
        byteArrayOf(lx.toByte(), ly.toByte(), 0, 0, lt.toByte(), 0, buttons.toByte(), (buttons shr 8).toByte())

    @Test fun directionLightsTheSideOfTheStick() {
        val c = base.copy(palette = listOf(0, blue), effect = Effect.DIRECTION)
        fun lit(x: Int, y: Int) = Effects.frame(c, 0, 50, null, InputTracker().update(state(x, y), 0)).ring(0)
        assertEquals(listOf(blue, blue, 0, 0), lit(0, -127)) // haut
        assertEquals(listOf(0, blue, blue, 0), lit(127, 0)) // droite
        assertEquals(listOf(0, 0, 0, blue), lit(-90, 90)) // bas gauche
        assertEquals(listOf(0, 0, 0, 0), lit(8, 8)) // jeu au centre
    }

    @Test fun impactLightsThePressedSideThenFades() {
        val t = InputTracker()
        t.update(state(), 1_000)
        t.update(state(buttons = 1 shl Button.UP.ordinal), 1_010)
        val held = t.update(state(buttons = 1 shl Button.UP.ordinal), 1_030) // maintenu : un seul appui
        assertEquals(1, held.presses.size)
        fun ring(time: Long, side: Int) = Effects.frame(base.copy(effect = Effect.IMPACT), time, 50, null, held).ring(side)
        assertTrue(ring(1_010, 0)[Frame.TL] != 0 && ring(1_010, 0)[Frame.BL] == 0)
        assertEquals(List(4) { 0 }, ring(1_010, 1))
        assertEquals(List(4) { 0 }, ring(3_000, 0))
    }

    @Test fun analogTriggerCountsAsPressAndFillsTheRing() {
        val input = InputTracker().update(state(lt = 255), 0)
        assertEquals(listOf(Button.L2), input.presses.map { it.button })
        val f = Effects.frame(base.copy(effect = Effect.TRIGGERS), 0, 50, null, input)
        assertEquals(List(4) { blue }, f.ring(0))
        assertTrue(f.ring(1).all { it != 0 && it and 0xFF == 0 })
    }

    @Test fun energyRisesThenDecays() {
        val t = InputTracker()
        repeat(6) { t.update(state(buttons = 1), it * 200L); t.update(state(), it * 200L + 100) }
        val high = t.input.energyAt(1_100, 1500f)
        assertTrue(high > 0.5f)
        assertTrue(t.input.energyAt(9_000, 1500f) < 0.05f)
    }

    @Test fun looksSurviveSaving() {
        for (e in Effect.entries) {
            val look = base.copy(effect = e, palette = four, points = 2, motion = Motion.BOTH, rings = Rings.LEFT, speed = 0.37f)
            assertEquals(look, Looks.decode(Looks.encode(look)))
        }
        assertEquals(null, Looks.decode(""))
        assertEquals(null, Looks.decode("DISPARU;1;2"))
    }

    @Test fun hourglassPoursLeftIntoRight() {
        val start = at(Effect.HOURGLASS, 0); val end = at(Effect.HOURGLASS, 12_000)
        assertEquals(List(4) { red }, start.ring(0)); assertTrue(start.ring(1).all { it shr 16 < 20 })
        assertTrue(end.ring(0).all { (it and 255) + (it shr 16) < 20 }); assertEquals(List(4) { blue }, end.ring(1))
    }

    @Test fun pendulumIsMirrored() {
        assertEquals(listOf(0, 3, 2, 1, 0).map { listOf(Frame.TL, Frame.BL, Frame.BR, Frame.TR)[it] }.first(), at(Effect.PENDULUM, 0).ring(0).indexOf(red))
        for (t in 0L..12_000 step 500) {
            val f = at(Effect.PENDULUM, t)
            assertEquals(f.ring(0), listOf(1, 0, 3, 2).map { f.ring(1)[it] })
        }
    }

    @Test fun snakeGrowsAndShrinks() {
        val sizes = (0L..60_000 step 250).map { t -> at(Effect.SNAKE, t, base.copy(palette = listOf(0xFFFFFF, 0xFFFFFF))).leds.count { it > 0x404040 } }
        assertTrue("$sizes", sizes.min() <= 2 && sizes.max() in 5..7)
    }

    /** Aucun effet ne dépasse 3 éclairs par seconde sur une même LED, même à vitesse maximale. */
    @Test fun nothingStrobes() {
        for (e in Effect.entries.filter { it.kind != Kind.REACTIVE }) {
            val c = base.copy(speed = 1f, points = 4, motion = Motion.BOTH, zones = Frame(0xFFFFFF, 0xFFFFFF), palette = listOf(0xFFFFFF, 0xFFFFFF))
            val frames = (0L..20_000 step 20).map { at(e, it, c).leds.map { l -> Accents.luminance(l) } }
            for (led in 0 until Frame.SIZE) {
                var on = false; val starts = mutableListOf<Int>()
                frames.forEachIndexed { i, f -> if (!on && f[led] > 0.5) { on = true; starts += i } else if (on && f[led] < 0.25) on = false }
                assertTrue("$e clignote trop", starts.windowed(4).none { it[3] - it[0] < 50 })
            }
        }
    }

    @Test fun paintKeepsTheLastColorPerSide() {
        val t = InputTracker()
        t.update(state(buttons = 1 shl Button.EAST.ordinal), 0)
        val input = t.update(state(), 9_000)
        val f = Effects.frame(base.copy(effect = Effect.PAINT), 9_000, 50, null, input)
        assertEquals(List(4) { blue }, f.ring(1))
        assertEquals(List(4) { 0x400000 }, f.ring(0))
    }

    @Test fun echoReachesTheOtherRingLater() {
        val input = InputTracker().update(state(buttons = 1 shl Button.SOUTH.ordinal), 0)
        fun ring(time: Long, side: Int) = Effects.frame(base.copy(effect = Effect.ECHO), time, 50, null, input).ring(side)
        assertTrue(ring(0, 1).all { it == red } && ring(0, 0).all { it == 0 })
        assertTrue(ring(400, 0)[Frame.TR] > 0 && ring(400, 0)[Frame.TL] == 0)
    }

    @Test fun accentIsAlwaysReadable() {
        val dark = Accents.luminance(0x0B0C10)
        for (color in listOf(0, 0x0000FF, 0x3000C0, 0xFF0000, 0x808080, 0xFFFFFF, 0x00FF00, 0x100000)) for (e in Effect.entries) {
            val accent = Accents.of(LedConfig(effect = e, zones = Frame(color, color), palette = listOf(color, color)))
            assertTrue("$e $color", (Accents.luminance(accent) + 0.05) / (dark + 0.05) >= 6)
        }
    }

    @Test fun spinTurnsFixedColorsInMirror() {
        assertEquals(zones, at(Effect.SPIN, 0))
        val next = at(Effect.SPIN, 3_000)
        assertEquals(listOf(3, 0, 1, 2).map { zones.ring(0)[it] }, next.ring(0))
        assertEquals(listOf(1, 2, 3, 0).map { zones.ring(1)[it] }, next.ring(1))
    }

    @Test fun swapExchangesRings() {
        assertEquals(zones, at(Effect.SWAP, 0))
        assertEquals(Frame(zones.ring(1) + zones.ring(0)), at(Effect.SWAP, 6_000))
    }

    @Test fun scanCrossesBothRings() {
        assertEquals(listOf(Frame.TL, Frame.BL), (0..7).filter { at(Effect.SCAN, 0).leds[it] == red })
        val end = at(Effect.SCAN, 6_000)
        assertTrue(end.leds[4 + Frame.TR] > 0 && end.leds[4 + Frame.BR] > 0 && end.ring(0).all { it == 0 })
    }

    @Test fun comboFillsOneLedPerPressThenEmpties() {
        val t = InputTracker()
        repeat(3) { t.update(state(buttons = 1), it * 200L); t.update(state(), it * 200L + 100) }
        fun lit(time: Long) = Effects.frame(base.copy(effect = Effect.COMBO), time, 50, null, t.input).ring(1).count { (it shr 16) + (it and 255) > 100 }
        assertEquals(3, lit(600)); assertEquals(0, lit(4_000))
    }

    @Test fun duoMixesStickAndButtons() {
        val input = InputTracker().update(state(lx = 127, buttons = 1 shl Button.LEFT.ordinal), 0)
        val c = base.copy(effect = Effect.DUO, palette = listOf(0, blue, red))
        assertEquals(listOf(red, blue, blue, red), Effects.frame(c, 0, 50, null, input).ring(0))
    }

    @Test fun fireworkStartsAtTheButtonThenSpreads() {
        val input = InputTracker().update(state(buttons = 1 shl Button.UP.ordinal), 0)
        fun ring(time: Long) = Effects.frame(base.copy(effect = Effect.FIREWORK), time, 50, null, input).ring(0)
        assertEquals(listOf(0xFFFFFF, 0xFFFFFF, 0, 0), ring(0))
        assertTrue(ring(500).all { it != 0 }); assertTrue(ring(2_500).all { it == 0 })
    }

    @Test fun palettesAreValidAndDistinct() {
        assertTrue(Palettes.all.all { it.colors.size in Palettes.MIN..Palettes.MAX })
        assertEquals(Palettes.all.size, Palettes.all.map { it.name }.toSet().size)
        assertEquals(Palettes.all.size, Palettes.all.map { it.colors }.toSet().size)
    }

    @Test fun shuffleAlwaysChangesAndKeepsUserChoices() {
        val random = kotlin.random.Random(1)
        var c = base.copy(active = true, rings = Rings.LEFT, brightness = 0.3f, speed = 0.8f)
        val seen = mutableSetOf<Effect>()
        repeat(1_000) {
            val n = Shuffle.next(c, random)
            assertNotEquals(c.effect, n.effect)
            assertTrue(n.effect.usesPalette && n.effect.kind != Kind.REACTIVE || n.effect.kind == Kind.ZONES)
            assertTrue(n.palette.size in 2..4 && n.palette.toSet().size == n.palette.size)
            assertEquals(c.copy(effect = n.effect, palette = n.palette, zones = n.zones, points = n.points, motion = n.motion), n)
            seen += n.effect; c = n
        }
        assertEquals(Shuffle.POOL.toSet(), seen)
    }

    @Test fun dominoFallsFromLeftToRightWithoutJump() {
        assertEquals(List(8) { red }, at(Effect.DOMINO, 0).leds)
        val half = at(Effect.DOMINO, 9_600) // 4 LED sur 8
        assertEquals(List(4) { blue }, half.ring(0)); assertEquals(List(4) { red }, half.ring(1))
        assertEquals(List(8) { blue }, at(Effect.DOMINO, 23_000).leds)
        assertEquals(List(8) { blue }, at(Effect.DOMINO, 24_000).leds)
    }

    @Test fun windmillAlwaysTurnsForwardWithTwoBlades() {
        val c = base.copy(palette = listOf(0xFFFFFF, 0xFFFFFF))
        assertEquals(at(Effect.WINDMILL, 0, c).ring(0)[0], at(Effect.WINDMILL, 0, c).ring(0)[2])
        val x = { t: Double -> t + 0.28 * kotlin.math.sin(2 * Math.PI * t / 3) }
        assertTrue((0..300).all { x((it + 1) / 100.0) > x(it / 100.0) })
    }

    @Test fun shadowDarkensTheSideOfTheStick() {
        val input = InputTracker().update(state(ly = -127), 0)
        val ring = Effects.frame(base.copy(effect = Effect.SHADOW, palette = listOf(red, 0)), 0, 50, null, input).ring(0)
        assertEquals(listOf(0, 0, red, red), ring)
    }

    @Test fun chargeGrowsWithTheTrigger() {
        fun level(v: Int) = Effects.frame(base.copy(effect = Effect.CHARGE, palette = listOf(red, red)), 500, 50, null, InputTracker().update(state(lt = v), 0)).ring(0).sumOf { it shr 16 }
        assertTrue(level(0) < level(120) && level(120) < level(255))
    }

    @Test fun pianoGivesEachButtonItsOwnHue() {
        val colors = Button.entries.filter { it != Button.L2 && it != Button.R2 }.map { b ->
            Effects.frame(base.copy(effect = Effect.PIANO), 0, 50, null, InputTracker().update(state(buttons = 1 shl b.ordinal), 0)).ring(b.side)[0]
        }
        assertEquals(colors.size, colors.toSet().size)
    }

    @Test fun shuffleCanStayInFavorites() {
        val random = kotlin.random.Random(2)
        val pool = Shuffle.usable(listOf(Effect.SCREEN, Effect.DIRECTION, Effect.OFF, Effect.STORM, Effect.LAVA))
        assertEquals(listOf(Effect.DIRECTION, Effect.STORM, Effect.LAVA), pool)
        var c = base
        val seen = List(200) { Shuffle.next(c, random, pool).also { n -> assertNotEquals(c.effect, n.effect); c = n }.effect }
        assertEquals(pool.toSet(), seen.toSet())
        val one = Shuffle.next(base.copy(effect = Effect.LAVA), random, listOf(Effect.LAVA))
        assertEquals(Effect.LAVA, one.effect); assertNotEquals(base.palette, one.palette)
    }

    @Test fun effectNamesAreUnique() {
        assertEquals(116, Effect.entries.size)
        assertEquals(116, Effect.entries.map { it.label }.toSet().size)
    }

    @Test fun batonVisitsOneRingThenTheOther() {
        val visited = (0 until 8).map { t -> at(Effect.BATON, t * 3_000L, base.copy(palette = listOf(red, red))).leds.indexOf(red) }
        assertEquals((0..7).toSet(), visited.toSet())
        assertTrue(visited.take(4).all { it < 4 })
    }

    @Test fun kaleidoscopeIsMirrored() {
        for (t in 0L..30_000 step 700) at(Effect.KALEIDOSCOPE, t).let { f -> assertEquals(f.ring(0), listOf(1, 0, 3, 2).map { f.ring(1)[it] }) }
    }

    @Test fun memoryKeepsTheLastFourButtons() {
        val t = InputTracker()
        // 5 appuis à droite : le premier est oublié.
        listOf(Button.EAST, Button.SOUTH, Button.SOUTH, Button.SOUTH, Button.SOUTH).forEachIndexed { i, b ->
            t.update(state(buttons = 1 shl b.ordinal), i * 5_000L); t.update(state(), i * 5_000L + 100)
        }
        assertEquals(List(4) { Button.SOUTH }, t.input.history[1]); assertTrue(t.input.history[0].isEmpty())
        val ring = Effects.frame(base.copy(effect = Effect.MEMORY), 90_000, 50, null, t.input).ring(1)
        assertTrue(ring.all { it shr 16 > 80 && it and 255 == 0 })
    }

    @Test fun shockwaveCrossesFromThePressedSide() {
        val input = InputTracker().update(state(buttons = 1 shl Button.LEFT.ordinal), 0)
        fun lit(time: Long) = Effects.frame(base.copy(effect = Effect.SHOCKWAVE), time, 50, null, input).leds.map { it != 0 }
        assertTrue(lit(0)[Frame.TL] && !lit(0)[4 + Frame.TR]); assertTrue(lit(1_200)[4 + Frame.TR] && !lit(1_200)[Frame.TL]); assertTrue(lit(2_400).none { it })
    }

    @Test fun tugFavorsTheBusySide() {
        val t = InputTracker()
        repeat(4) { t.update(state(buttons = 1), it * 200L); t.update(state(), it * 200L + 100) }
        fun f(time: Long) = Effects.frame(base.copy(effect = Effect.TUG, palette = listOf(red, red)), time, 50, null, t.input)
        assertTrue(f(700).leds[4] > 3 * f(700).leds[0]); assertEquals(f(9_000).leds[0], f(9_000).leds[4])
    }

    @Test fun twinsShowBothSticksOnBothRings() {
        val f = Effects.frame(base.copy(effect = Effect.TWINS), 0, 50, null, InputTracker().update(state(ly = -127), 0))
        assertEquals(f.ring(0), f.ring(1)); assertTrue(f.leds[Frame.TL] shr 16 == 255 && f.leds[Frame.BL] shr 16 < 20)
    }

    @Test fun trailRemembersWhereTheStickWas() {
        val t = InputTracker()
        t.update(state(ly = -127), 0)
        val released = t.update(state(), 3_000) // tenu 3 s sans bouger, puis lâché
        fun ring(time: Long) = Effects.frame(base.copy(effect = Effect.TRAIL, palette = listOf(0xFFFFFF, 0xFFFFFF)), time, 50, null, released).ring(0).map { it and 255 }
        assertTrue(ring(3_000)[Frame.TL] == 255 && ring(3_000)[Frame.BL] < 20)
        assertTrue(ring(4_000)[Frame.TL] in 30..200); assertTrue(ring(9_000).all { it < 20 })
    }

    @Test fun sonarComesBack() {
        val input = InputTracker().update(state(buttons = 1 shl Button.LEFT.ordinal), 0)
        fun left(time: Long) = Effects.frame(base.copy(effect = Effect.SONAR, palette = listOf(0xFFFFFF, 0xFFFFFF)), time, 50, null, input).leds[Frame.TL] and 255
        assertTrue(left(0) > 200 && left(1_700) == 0 && left(3_500) in 60..130 && left(4_500) == 0)
    }

    @Test fun pilotMixesBothTriggers() {
        fun f(l: Int) = Effects.frame(base.copy(effect = Effect.PILOT), 0, 50, null, InputTracker().update(state(lt = l), 0)).ring(0)
        assertTrue(f(255).all { it shr 16 == 255 }); assertTrue(f(127)[Frame.BL] shr 16 > 240 && f(127)[Frame.TL] shr 16 < 20)
    }

    @Test fun cardsChangeColorOnlyInTheDark() {
        val c = base.copy(palette = four)
        for (t in 0L..200_000 step 40) for (side in 0..1) {
            val a = at(Effect.CARDS, t, c).ring(side)[0]; val b = at(Effect.CARDS, t + 40, c).ring(side)[0]
            if (Accents.luminance(a) > 0.1 && Accents.luminance(b) > 0.1) assertTrue("$a $b", (a and 0xFF > 0) == (b and 0xFF > 0) && (a shr 16 > 0) == (b shr 16 > 0))
        }
    }

    private val flash = Creation("a", "Éclairs | 50 %; ok", listOf(Frame(0, 0), Frame(0xFFFFFF, 0xFFFFFF)), smooth = false)

    @Test fun creationSurvivesSaving() {
        val c = Creation.example("x1", "Été, à 2").copy(bounce = true)
        for (creation in listOf(c, flash)) {
            assertEquals(creation, Creation.decode(creation.encode()))
            val look = base.copy(effect = Effect.CUSTOM, custom = creation)
            assertEquals(look, Looks.decode(Looks.encode(look)))
        }
        assertEquals(null, Creation.decode("")); assertEquals(null, Creation.decode("a|b|1|0|1,2"))
        // Ambiance enregistrée par une version précédente.
        assertEquals(base, Looks.decode(Looks.encode(base).split(";").take(8).joinToString(";")))
    }

    @Test fun creationPlaysInOrder() {
        val c = Creation("a", "a", List(3) { Frame(it + 1, it + 1) }, smooth = false)
        fun order(c: Creation) = (0L until 8).map { c.stepAt(it * 1_500 + 10, 0f) }
        assertEquals(listOf(0, 1, 2, 0, 1, 2, 0, 1), order(c))
        assertEquals(listOf(0, 1, 2, 1, 0, 1, 2, 1), order(c.copy(bounce = true)))
        assertEquals(0x808080, flash.copy(smooth = true).frameAt(750, 0f).leds[0])
        assertEquals(0, flash.frameAt(750, 0f).leds[0])
    }

    @Test fun creationToolsTurnAndMirror() {
        val f = Frame(listOf(1, 2, 3, 4, 5, 6, 7, 8))
        assertEquals(listOf(4, 1, 2, 3, 6, 7, 8, 5), Creation.turned(f).leds)
        assertEquals(listOf(1, 2, 3, 4, 2, 1, 4, 3), Creation.mirrored(f).leds)
        assertEquals(f, generateSequence(f, Creation::turned).elementAt(4))
    }

    /** Le pire cas qu'on puisse dessiner : noir et blanc, sans fondu, à pleine vitesse. */
    @Test fun creationCannotStrobe() {
        val starts = (0L..20_000).filter { flash.frameAt(it, 1f).leds[0] != 0 && flash.frameAt(it - 1, 1f).leds[0] == 0 }
        assertTrue(starts.windowed(4).none { it[3] - it[0] < 1_000 })
    }

    @Test fun shuffleIncludesCreations() {
        val random = kotlin.random.Random(3)
        val mine = listOf("a", "b", "c").map { Creation.example(it, it) }
        fun share(creations: List<Creation>): Float {
            var c = base
            return List(4_000) { Shuffle.next(c, random, creations = creations).also { n ->
                assertTrue(c.effect != n.effect || c.custom != n.custom); c = n
            } }.count { it.effect == Effect.CUSTOM } / 4_000f
        }
        assertEquals(0f, share(emptyList())); assertTrue(share(mine.take(1)) in 0.06f..0.13f); assertTrue(share(mine) in 0.18f..0.28f)
        // Favoris : un effet et une création alternent, une création seule reste.
        var c = base.copy(effect = Effect.LAVA)
        repeat(20) { i ->
            c = Shuffle.next(c, random, listOf(Effect.LAVA), mine.take(1), even = true)
            assertEquals(if (i % 2 == 0) Effect.CUSTOM else Effect.LAVA, c.effect); if (i % 2 == 0) assertEquals(mine[0], c.custom)
        }
        val one = base.copy(effect = Effect.CUSTOM, custom = mine[0])
        assertEquals(one, Shuffle.next(one, random, emptyList(), mine.take(1), even = true))
        assertTrue(mine[0].visible && !Creation("n", "n", listOf(Creation.BLACK)).visible)
    }

    @Test fun backupRestoresEverything() {
        val a = Creation.example("a", "Été"); val b = Creation.example("b", "Pluie = 2").copy(bounce = true)
        val full = Backup(listOf(a, b), listOf(base.copy(effect = Effect.LAVA), base.copy(effect = Effect.CUSTOM, custom = a)), listOf(Effect.WAVE), listOf("b"))
        assertEquals(full, Backup.decode(full.encode())); assertEquals(full, Backup.decode(full.encode().replace("\n", "\r\n")))
        val empty = Backup(emptyList(), emptyList(), emptyList(), emptyList())
        assertEquals(Backup.Merge(full, 4, 0), empty.plus(full) { "?" })
        assertEquals(Backup.Merge(full, 0, 0), full.plus(full) { "?" })
        // Même identifiant, contenu différent : les deux versions restent, et l'étoile suit la bonne.
        val edited = Backup(listOf(b.copy(name = "Autre")), emptyList(), emptyList(), emptyList())
        val both = edited.plus(full) { "new" }.result
        assertEquals(listOf("b", "a", "new"), both.creations.map { it.id }); assertEquals(listOf("new"), both.starred)
        assertEquals(both, both.plus(full) { "encore" }.result)
    }

    @Test fun backupRejectsBadFiles() {
        assertEquals(null, Backup.decode("")); assertEquals(null, Backup.decode("PK\u0003\u0004 autre chose"))
        val bad = Backup.decode("THOR-LEDS 1\ncreation=a,b|x|1|0|1,2,3,4,5,6,7,8\ncreation=ok|%0A%0A|1|0|1,2,3,4,5,6,7,8\ncreation=z\nlook=LAVA;;;\n" +
            "look=" + Looks.encode(base).split(";").toMutableList().also { it[6] = "NaN" }.joinToString(";") + "\nfavorite=NOPE\nfavorite=CUSTOM\nstarred=zzz\nfutur=1")!!
        assertEquals(listOf("ok" to "Custom"), bad.creations.map { it.id to it.name }); assertTrue(bad.looks.isEmpty() && bad.favorites.isEmpty())
        assertTrue(Backup(emptyList(), emptyList(), emptyList(), emptyList()).plus(bad) { "?" }.result.starred.isEmpty())
        val many = Backup(List(40) { Creation.example("c$it", "c$it") }, List(30) { base.copy(points = 1, speed = it / 30f) }, emptyList(), listOf("c39"))
        val m = Backup(emptyList(), emptyList(), emptyList(), emptyList()).plus(many) { "?" }
        assertEquals(Creation.MAX_COUNT, m.result.creations.size); assertEquals(Looks.MAX, m.result.looks.size); assertEquals(16, m.skipped); assertTrue(m.result.starred.isEmpty())
    }

    @Test fun ledColorsMatchTheScreen() {
        // Teintes pures, gris et blanc : inchangés.
        for (c in listOf(0, 0xFF0000, 0x008000, 0x0000FF, 0xFFFF00, 0xFFFFFF, 0x404040)) assertEquals(c, Effects.ledColor(c))
        val gold = Effects.ledColor(0xFFD060)
        assertEquals(0xFF, gold shr 16); assertTrue((gold shr 8 and 0xFF) in 155..170); assertTrue((gold and 0xFF) in 25..35)
        assertTrue((Effects.ledColor(0x00C020) and 0xFF) < 6)
        for (c in listOf(0xFFD060, 0x2BE0D8, 0x7A00FF, 0x030201)) {
            val led = Effects.ledColor(c)
            assertEquals(maxOf(c shr 16, c shr 8 and 0xFF, c and 0xFF), maxOf(led shr 16, led shr 8 and 0xFF, led and 0xFF))
        }
    }

    @Test fun paletteLoops() {
        val p = listOf(red, 0x00FF00, blue)
        assertEquals(red, Effects.sample(p, 1f))
        assertEquals(Effects.sample(p, 0.4f), Effects.sample(p, 1.4f))
        assertEquals(Effects.sample(p, 0.75f), Effects.sample(p, -0.25f))
    }

    @Test fun screenCellsLandOnTheirLeds() {
        val w = 16; val h = 4; val stride = w * 4 + 12
        val top = listOf(red, 0x00FF00, blue, 0xFFFF00)
        val bottom = listOf(0, 0x00FFFF, 0xFF00FF, red)
        val pixels = ByteBuffer.allocate(stride * h)
        for (y in 0 until h) for (x in 0 until w) {
            val c = (if (y < 2) top else bottom)[x / 4]
            for (k in 0..2) pixels.put(y * stride + x * 4 + k, (c shr (16 - 8 * k)).toByte())
        }
        // Ordre : haut gauche, haut droit, bas droit, bas gauche.
        val expected = listOf(top[0], top[1], bottom[1], bottom[0], top[2], top[3], bottom[3], bottom[2])
        assertEquals(expected, ScreenColors.analyze(pixels, w, h, stride).leds)
    }

    @Test fun smootherReachesItsTarget() {
        val s = Smoother()
        assertNotEquals(zones, s.step(zones, 0.1f))
        repeat(200) { s.step(zones, 0.1f) }
        assertEquals(zones, s.step(zones, 0.1f))
    }
}
