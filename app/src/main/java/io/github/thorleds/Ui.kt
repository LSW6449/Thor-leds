@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.thorleds

import android.graphics.Color as AndroidColor
import android.os.BatteryManager
import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import kotlin.math.atan2
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.focus.focusProperties
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.delay

private val Background = Color(0xFF0B0C10)
private val CardColor = Color(0xFF15171E)
internal val Raised = Color(0xFF20232D)
internal val Muted = Color(0xFF9AA0AE)
/** Suit les couleurs de l'effet en cours, voir [Accents]. */
internal val Accent @Composable get() = MaterialTheme.colorScheme.primary

private fun colors(accent: Color) = darkColorScheme(
    primary = accent,
    onPrimary = Background,
    background = Background,
    surface = Background,
    surfaceContainerHigh = CardColor,
    secondaryContainer = accent,
    onSecondaryContainer = Background,
    onSurfaceVariant = Muted,
    outline = Color(0xFF3A3F4D),
    error = Color(0xFFFF8A80),
)

private val SWATCHES = listOf(
    // Vives
    0xFF0000, 0xFF3000, 0xFF5A00, 0xFF9000, 0xFFC000, 0xFFF000, 0x80FF00, 0x00FF40, 0x00FF90, 0x2BE0D8,
    0x00D0FF, 0x0090FF, 0x0030FF, 0x4000FF, 0x8000FF, 0xC000FF, 0xFF00C8, 0xFF0070,
    // Douces
    0xFF4D8D, 0xFF90B0, 0xFFB080, 0xFFE090, 0xA0FFB0, 0x90E0FF, 0xA0A0FF, 0xD0A0FF, 0xFFD0A0, 0xFFFFFF,
)

/** Famille de la liste ; les créations ont leur propre onglet. */
private val Effect.family get() = if (kind == Kind.CREATED) Kind.ZONES else kind

/** Groupes de LED, en indices de [Frame.leds]. */
private val SELECTIONS = listOf(
    R.string.select_all to (0..7).toSet(),
    R.string.left to (0..3).toSet(),
    R.string.right to (4..7).toSet(),
    R.string.select_top to setOf(0, 1, 4, 5),
    R.string.select_bottom to setOf(2, 3, 6, 7),
)

/** Contour visible autour de l'élément choisi à la croix directionnelle. */
@Composable
internal fun Modifier.focusRing(shape: Shape): Modifier {
    var focused by remember { mutableStateOf(false) }
    return onFocusChanged { focused = it.hasFocus }
        .border(3.dp, if (focused) Color.White else Color.Transparent, shape)
        .padding(if (focused) 4.dp else 0.dp)
}

private fun Int.opaque() = Color(this or (0xFF shl 24))

enum class Tab(@param:StringRes val label: Int) {
    EFFECTS(R.string.tab_effects), CREATE(R.string.tab_create), CUSTOM(R.string.tab_customize), LOOKS(R.string.tab_scenes)
}

/** Nom de l'effet en cours, ou de la création. */
@Composable
private fun LedConfig.title() = custom?.name?.takeIf { effect == Effect.CUSTOM } ?: stringResource(effect.label)

@Composable
internal fun Modifier.described(@StringRes text: Int, vararg args: Any): Modifier {
    val description = stringResource(text, *args)
    return semantics { contentDescription = description }
}

@Composable
private fun percent(value: Float) = stringResource(R.string.percent, (value * 100).toInt())

@Composable
fun LedApp(
    store: LedStore,
    tab: Tab,
    onTab: (Tab) -> Unit,
    onEffect: (Effect) -> Unit,
    onLook: (LedConfig) -> Unit,
    onActive: (Boolean) -> Unit,
    onShuffle: (Int) -> Unit,
    onPlay: (Creation) -> Unit,
) {
    val preview = store.preview.collectAsState()
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    val config by store.config.collectAsState()
    val shuffle by store.shuffle.collectAsState()
    val favorites by store.favorites.collectAsState()
    val creations by store.creations.collectAsState()
    val starred by store.favoriteCreations.collectAsState()
    // Famille affichée dans l'onglet Effets ; null pour les favoris. Gardée d'un onglet à l'autre.
    var family by rememberSaveable { mutableStateOf(config.effect.family.takeIf { config.effect !in favorites }) }
    LaunchedEffect(config.effect) {
        // Suit l'effet en cours, sans quitter les favoris ni sauter à chaque tirage aléatoire.
        if (shuffle == 0 && family != null) family = config.effect.family
    }
    val border by store.border.collectAsState()
    val supported by store.supported.collectAsState()
    val screen = store.screen.collectAsState()
    val input = store.input.collectAsState()
    val padFound by remember { derivedStateOf { input.value != null } }
    var selection by remember { mutableStateOf(SELECTIONS[0].second) }
    val ringProblem by store.ringProblem.collectAsState()

    // Lue uniquement pendant le dessin : l'animation ne recompose pas l'écran.
    val clock = remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            withFrameMillis { clock.longValue = SystemClock.elapsedRealtime() }
            delay(25) // environ 30 images/s suffisent, inutile de suivre les 120 Hz de l'écran
        }
    }
    val context = LocalContext.current
    val battery = remember {
        context.getSystemService(BatteryManager::class.java)
            .getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).coerceIn(0, 100)
    }
    val live: () -> Frame = {
        // Aperçu relevé dans les faibles luminosités, illisibles à l'écran sinon.
        val level = if (config.brightness == 0f) 0f else 0.3f + 0.7f * config.brightness
        val frame = preview.value?.map { Effects.scale(it, level) }
            ?: Effects.frame(config.copy(brightness = level), clock.longValue, battery, screen.value, input.value ?: Input())
        if (config.active && !ringProblem.isNullOrEmpty()) Effects.single(frame) else frame
    }

    val accent by animateColorAsState(Accents.of(config).opaque(), tween(350), label = "accent")
    MaterialTheme(colors(accent)) {
        Surface(Modifier.fillMaxSize()) {
            BoxWithConstraints(
                Modifier
                    .drawBehind {
                        val f = live()
                        glow(average(f.ring(0)), Offset(0f, 0f))
                        glow(average(f.ring(1)), Offset(size.width, 0f))
                    }
                    .drawWithContent {
                        drawContent()
                        when (border) {
                            Border.LEDS -> edge(perimeter(live()))
                            Border.RAINBOW -> edge(rainbow(clock.longValue))
                            Border.NONE -> {}
                        }
                    }
                    .safeDrawingPadding()
            ) {
                val wide = maxWidth >= 720.dp
                val tight = maxWidth < 580.dp
                val hero = @Composable {
                    // Une ambiance peut contenir une création supprimée depuis : pas d'étoile pour elle.
                    val creation = creations.find { config.effect == Effect.CUSTOM && it.id == config.custom?.id }
                    val favorite = if (config.effect == Effect.CUSTOM) creation?.let { it.id in starred } else config.effect in favorites
                    Hero(config, shuffle > 0, favorite, { if (creation != null) store.toggleFavorite(creation) else store.toggleFavorite(config.effect) }, wide, tight, live, selection, { selection = it }, onActive) {
                        // Sur un petit écran, l'éditeur a besoin de toute la hauteur.
                        if (!(tight && tab == Tab.CREATE && editing != null)) QuickSliders(store, config)
                        if (wide && config.effect.usesPalette) {
                            QuickPalettes(config.palette) { palette -> store.update { it.copy(palette = palette) } }
                        }
                    }
                    Notices(config, supported, screen.value != null, padFound, ringProblem) { store.ringRetry.value++ }
                }
                val panel = @Composable { modifier: Modifier ->
                    Column(modifier, Arrangement.spacedBy(12.dp)) {
                        Tabs(tab, onTab)
                        // Chaque onglet garde sa position de défilement.
                        val scrolls = Tab.entries.associateWith { rememberScrollState() }
                        Column(
                            Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(24.dp)).verticalScroll(scrolls.getValue(tab)),
                            Arrangement.spacedBy(12.dp),
                        ) {
                            when (tab) {
                                Tab.EFFECTS -> {
                                    ShuffleCard(store, config, onShuffle, onLook)
                                    EffectsTab(config, family, { family = it }, favorites, store::toggleFavorite, store, onPlay, clock, battery, onEffect)
                                }
                                Tab.CREATE -> CreateTab(
                                    store, config, clock, battery, editing, { editing = it }, tight, onPlay,
                                )
                                Tab.CUSTOM -> CustomTab(store, config, selection) { selection = it }
                                Tab.LOOKS -> LooksTab(store, config, clock, battery, onLook)
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
                if (wide) {
                    Row(
                        Modifier.fillMaxSize().padding(start = 20.dp, top = 20.dp, end = 20.dp),
                        Arrangement.spacedBy(20.dp),
                    ) {
                        Column(
                            Modifier.weight(0.4f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(bottom = 20.dp),
                            Arrangement.spacedBy(14.dp),
                        ) { hero() }
                        panel(Modifier.weight(0.6f).fillMaxHeight())
                    }
                } else {
                    Column(
                        Modifier.fillMaxSize().padding(start = 16.dp, top = 12.dp, end = 16.dp),
                        Arrangement.spacedBy(10.dp),
                    ) {
                        hero()
                        panel(Modifier.fillMaxWidth().weight(1f))
                    }
                }
            }
        }
    }
}

private fun average(c: List<Int>) = Effects.blend(Effects.blend(c[0], c[2], 0.5f), Effects.blend(c[1], c[3], 0.5f), 0.5f)

private fun DrawScope.glow(color: Int, center: Offset) {
    val radius = size.maxDimension * 0.55f
    drawCircle(
        Brush.radialGradient(listOf(color.opaque().copy(alpha = 0.22f), Color.Transparent), center, radius),
        radius, center,
    )
}

// ---------------------------------------------------------------- Contour

/** Les 8 LED réparties autour de l'écran : l'anneau gauche à gauche, le droit à droite. */
private fun DrawScope.perimeter(frame: Frame): Array<Pair<Float, Color>> {
    val points = List(Frame.SIZE) { i ->
        val p = i % Frame.RING
        val column = i / Frame.RING * 2 + if (p == Frame.TR || p == Frame.BR) 1 else 0
        val x = size.width * (column / 3f - 0.5f)
        val y = size.height * if (p == Frame.BL || p == Frame.BR) 0.5f else -0.5f
        // Angle depuis la droite, dans le sens horaire, comme le dégradé tournant.
        (atan2(y, x) / (2 * PI.toFloat())).mod(1f) to frame.leds[i]
    }.sortedBy { it.first }
    // Raccord entre la dernière et la première, à droite de l'écran.
    val first = points.first()
    val last = points.last()
    val gap = first.first + 1 - last.first
    val seam = Effects.blend(last.second, first.second, (1 - last.first) / gap)
    return (listOf(0f to seam) + points + (1f to seam)).map { it.first to it.second.lit(1f) }.toTypedArray()
}

/** Un tour de toutes les teintes en 6 s. */
private fun rainbow(now: Long): Array<Pair<Float, Color>> {
    val turn = now % 6000 / 6000f
    return Array(13) { i -> i / 12f to Effects.hsv(((i / 12f - turn).mod(1f)) * 360, 1f, 1f).opaque() }
}

/** Trait lumineux le long des bords, avec un halo vers l'intérieur. */
private fun DrawScope.edge(stops: Array<Pair<Float, Color>>) {
    val brush = Brush.sweepGradient(*stops, center = center)
    val corner = CornerRadius(18.dp.toPx())
    for ((width, alpha) in EDGE) {
        val w = width.toPx()
        drawRoundRect(brush, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), corner, alpha = alpha, style = Stroke(w))
    }
}

/** Épaisseur et opacité des traits superposés : assez de couches pour que le halo paraisse continu. */
private val EDGE = List(10) { (15 - it * 1.2f).dp to 0.045f } + (3.dp to 1f)

// ---------------------------------------------------------------- Aperçu principal

@Composable
private fun Hero(
    config: LedConfig,
    shuffling: Boolean,
    /** null si l'effet en cours ne peut pas être mis en favori. */
    favorite: Boolean?,
    onFavorite: () -> Unit,
    wide: Boolean,
    tight: Boolean,
    live: () -> Frame,
    selection: Set<Int>,
    onSelect: (Set<Int>) -> Unit,
    onActive: (Boolean) -> Unit,
    sliders: @Composable () -> Unit,
) {
    val title = @Composable {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    config.title(),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = if (wide) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    when {
                        !config.active -> stringResource(R.string.state_paused)
                        shuffling -> stringResource(R.string.shuffle_mode)
                        else -> stringResource(R.string.state_active)
                    },
                    color = if (config.active) Accent else Muted,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            LanguageButton()
            if (favorite != null) Box(
                Modifier
                    .size(44.dp)
                    .focusRing(CircleShape)
                    .clip(CircleShape)
                    .toggleable(favorite) { onFavorite() }
                    .described(R.string.favorite_effect),
                Alignment.Center,
            ) { Star(favorite, 24.dp) }
            Spacer(Modifier.width(8.dp))
            Switch(config.active, onActive, Modifier.focusRing(CircleShape).described(R.string.control_leds))
        }
    }
    if (wide) {
        title()
        RingPair(config, live, selection, onSelect, Modifier.fillMaxWidth().padding(vertical = 8.dp)) { it.weight(1f).widthIn(max = 190.dp) }
        sliders()
    } else {
        // Écran du bas : tout tient sur une bande, pour laisser la place aux onglets.
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            RingPair(config, live, selection, onSelect, Modifier) { it.width(if (tight) 76.dp else 104.dp) }
            Column(Modifier.weight(1f)) {
                title()
                if (!tight) sliders()
            }
        }
        if (tight) sliders()
    }
}

/** Les deux anneaux. Avec les effets à couleurs fixes, toucher un quart le choisit. */
@Composable
private fun RingPair(
    config: LedConfig,
    live: () -> Frame,
    selection: Set<Int>,
    onSelect: (Set<Int>) -> Unit,
    modifier: Modifier,
    size: RowScope.(Modifier) -> Modifier,
) {
    val editable = config.effect.kind == Kind.ZONES
    Row(modifier, Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)) {
        for (side in 0..1) {
            Canvas(
                size(Modifier)
                    .aspectRatio(1f)
                    .pointerInput(editable) {
                        if (editable) detectTapGestures {
                            val right = it.x > this.size.width / 2
                            val position = if (it.y < this.size.height / 2) (if (right) Frame.TR else Frame.TL)
                            else (if (right) Frame.BR else Frame.BL)
                            onSelect(setOf(side * Frame.RING + position))
                        }
                    }
            ) {
                ring(live().ring(side), halo = true)
                if (editable) marker(List(Frame.RING) { side * Frame.RING + it in selection })
            }
        }
    }
}

/** Les réglages les plus utilisés, visibles dans tous les onglets. */
@Composable
private fun QuickSliders(store: LedStore, config: LedConfig) {
    Column {
        LabeledSlider(stringResource(R.string.brightness), config.brightness, 0f..1f, percent(config.brightness)) { v ->
            store.update { it.copy(brightness = v) }
        }
        if (config.effect.usesSpeed) SpeedSlider(store, config)
    }
}

@Composable
internal fun SpeedSlider(store: LedStore, config: LedConfig) {
    val label = if (config.effect == Effect.SCREEN) stringResource(R.string.responsiveness) else stringResource(R.string.speed)
    LabeledSlider(label, config.speed, 0f..1f, percent(config.speed)) { v ->
        store.update { it.copy(speed = v) }
    }
}

@Composable
private fun Notices(
    config: LedConfig,
    supported: Boolean,
    following: Boolean,
    padFound: Boolean,
    ringProblem: String?,
    onRetry: () -> Unit,
) {
    if (!config.active) return
    when {
        !supported -> Notice(
            stringResource(R.string.error_unsupported), MaterialTheme.colorScheme.error
        )
        config.effect == Effect.SCREEN && !following -> Notice(
            stringResource(R.string.screen_paused), Accent
        )
        !ringProblem.isNullOrEmpty() -> {
            Notice(stringResource(R.string.one_color_only, ringProblem), Accent)
            TextButton(onRetry) { Text(stringResource(R.string.retry)) }
        }
        config.effect.kind == Kind.REACTIVE && !padFound -> Notice(stringResource(R.string.looking_for_pad), Muted)
    }
}

@Composable
private fun Notice(text: String, color: Color) {
    Text(
        text,
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Raised).padding(14.dp),
        color = color,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** Une LED faible laisse voir le diffuseur : son intensité devient de l'opacité, pas du noir. */
private fun Int.lit(alpha: Float): Color {
    val r = (this shr 16) and 0xFF
    val g = (this shr 8) and 0xFF
    val b = this and 0xFF
    val peak = maxOf(r, g, b)
    if (peak == 0) return Color.Transparent
    return Color(r / peak.toFloat(), g / peak.toFloat(), b / peak.toFloat(), alpha * sqrt(peak / 255f))
}

/** Anneau dont les LED voisines se fondent, comme à travers le diffuseur du joystick. */
internal fun DrawScope.ring(leds: List<Int>, halo: Boolean) {
    val side = size.minDimension
    val width = side * 0.09f
    val radius = side * 0.36f
    fun brush(alpha: Float): Brush {
        val right = Effects.blend(leds[Frame.TR], leds[Frame.BR], 0.5f).lit(alpha)
        // Le dégradé part de la droite et tourne dans le sens horaire.
        return Brush.sweepGradient(
            0f to right,
            0.125f to leds[Frame.BR].lit(alpha),
            0.375f to leds[Frame.BL].lit(alpha),
            0.625f to leds[Frame.TL].lit(alpha),
            0.875f to leds[Frame.TR].lit(alpha),
            1f to right,
        )
    }
    drawCircle(Color(0xFF262A35), radius, style = Stroke(width))
    if (halo) {
        for (i in 4 downTo 1) drawCircle(brush(0.09f), radius, style = Stroke(width * (1 + i * 0.55f)))
    }
    drawCircle(brush(1f), radius, style = Stroke(width))
    drawCircle(
        Brush.verticalGradient(listOf(Color(0xFF2C303C), Color(0xFF171A21))), side * 0.25f,
    )
}

private fun DrawScope.marker(selected: List<Boolean>) {
    val inset = size.minDimension * 0.02f
    val stroke = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round)
    val box = Size(size.width - inset * 2, size.height - inset * 2)
    // Le quart en haut à gauche commence à 180°, puis sens horaire.
    selected.forEachIndexed { i, on ->
        if (on) drawArc(Color.White, 180f + i * 90f + 10f, 70f, false, Offset(inset, inset), box, style = stroke)
    }
}

// ---------------------------------------------------------------- Onglets

@Composable
private fun Tabs(selected: Tab, onSelect: (Tab) -> Unit) {
    val position by animateFloatAsState(selected.ordinal.toFloat(), tween(220), label = "onglet")
    val accent = Accent
    Row(
        Modifier.fillMaxWidth().clip(CircleShape).background(CardColor).padding(4.dp).drawBehind {
            // La pastille glisse d'un onglet à l'autre.
            val width = size.width / Tab.entries.size
            drawRoundRect(accent, Offset(position * width, 0f), Size(width, size.height), CornerRadius(size.height / 2))
        }
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            Box(
                Modifier
                    .weight(1f)
                    .focusRing(CircleShape)
                    .clip(CircleShape)
                    .selectable(on, role = Role.Tab) { onSelect(tab) }
                    .padding(vertical = 12.dp),
                Alignment.Center,
            ) {
                Text(
                    stringResource(tab.label),
                    color = if (on) MaterialTheme.colorScheme.onPrimary else Color.White,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

/** Grille à colonnes égales, sans défilement propre. */
@Composable
internal fun <T> Grid(items: List<T>, minWidth: Dp, cell: @Composable (T, Modifier) -> Unit) {
    BoxWithConstraints {
        val columns = (maxWidth / minWidth).toInt().coerceIn(2, 4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp)) {
                    row.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Change d'effet et de couleurs tout seul, à intervalle régulier. */
@Composable
private fun ShuffleCard(store: LedStore, config: LedConfig, onShuffle: (Int) -> Unit, onLook: (LedConfig) -> Unit) {
    val seconds by store.shuffle.collectAsState()
    val before by store.beforeShuffle.collectAsState()
    val onlyFavorites by store.shuffleFavorites.collectAsState()
    val favorites by store.favorites.collectAsState()
    val creations by store.creations.collectAsState()
    val starred by store.favoriteCreations.collectAsState()
    val starredCreations = creations.count { it.visible && it.id in starred }
    val usable = Shuffle.usable(favorites).size + starredCreations
    val on = seconds > 0
    val shape = RoundedCornerShape(20.dp)
    // Aux couleurs du tirage en cours.
    val shown = config.custom?.takeIf { config.effect == Effect.CUSTOM }
        ?.steps?.flatMap { it.leds }?.filter { it != 0 }?.distinct()?.take(Palettes.MAX)?.takeIf { it.size > 1 }
    val border = Brush.horizontalGradient((shown ?: config.palette).map { it.opaque() })
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CardColor)
            .then(if (on) Modifier.border(2.dp, border, shape) else Modifier.border(2.dp, Raised, shape))
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .animateContentSize(),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.shuffle), fontWeight = FontWeight.Medium)
                Text(if (creations.any { it.visible }) stringResource(R.string.shuffle_hint_creations) else stringResource(R.string.shuffle_hint), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            Switch(
                on, { onShuffle(if (it) Shuffle.DEFAULT_SECONDS else 0) },
                Modifier.focusRing(CircleShape).described(R.string.shuffle_mode),
            )
        }
        if (on) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.Center) {
                Shuffle.INTERVALS.forEach { (value, label) -> Chip(value == seconds, label) { onShuffle(value) } }
                TextButton(store::shuffleNow, Modifier.focusRing(CircleShape)) { Text(stringResource(R.string.next)) }
                Chip(onlyFavorites, stringResource(R.string.only_favorites)) { store.setShuffleFavorites(!onlyFavorites) }
            }
            if (onlyFavorites && usable == 0) {
                Text(stringResource(R.string.no_favorites_shuffle), color = Muted, style = MaterialTheme.typography.bodySmall)
            } else if (onlyFavorites && usable == 1) {
                Text(if (starredCreations == 1) stringResource(R.string.one_favorite_creation) else stringResource(R.string.one_favorite_effect), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        } else before?.let { look ->
            TextButton({ onLook(look) }, Modifier.focusRing(CircleShape)) { Text(stringResource(R.string.restore_before)) }
        }
    }
}

@Composable
private fun EffectsTab(
    config: LedConfig,
    family: Kind?,
    onFamily: (Kind?) -> Unit,
    favorites: List<Effect>,
    onFavorite: (Effect) -> Unit,
    store: LedStore,
    onPlay: (Creation) -> Unit,
    clock: LongState,
    battery: Int,
    onEffect: (Effect) -> Unit,
) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        Chip(family == null, "★", Modifier.described(R.string.favorites)) { onFamily(null) }
        Kind.entries.filter { it != Kind.CREATED }.forEach { Chip(it == family, stringResource(it.label)) { onFamily(it) } }
    }
    val creations by store.creations.collectAsState()
    val starred by store.favoriteCreations.collectAsState()
    val mine = if (family == null) creations.filter { it.id in starred } else emptyList()
    if (family == null && favorites.isEmpty() && mine.isEmpty()) {
        Section(stringResource(R.string.no_favorites)) {
            Text(stringResource(R.string.no_favorites_hint), color = Muted)
        }
    }
    val effects = if (family == null) favorites else Effect.entries.filter { it.kind == family }
    Grid<Any>(effects + mine, 150.dp) { item, modifier ->
        if (item is Effect) EffectCard(
            item, item == config.effect, config, clock, battery, modifier, item in favorites, { onFavorite(item) },
        ) { onEffect(item) }
        else if (item is Creation) CreationCard(
            item, config.effect == Effect.CUSTOM && config.custom?.id == item.id, config, clock, battery,
            modifier, Modifier.fillMaxSize(), true, { store.toggleFavorite(item) },
        ) { onPlay(item) }
    }
}

@Composable
private fun LooksTab(store: LedStore, config: LedConfig, clock: LongState, battery: Int, onLook: (LedConfig) -> Unit) {
    val looks by store.looks.collectAsState()
    var deleting by remember { mutableStateOf(false) }
    val current = config.copy(active = false)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
        Button(store::saveLook, enabled = current !in looks) {
            Text(if (current in looks) stringResource(R.string.scene_saved) else stringResource(R.string.save_scene))
        }
        if (looks.isNotEmpty()) {
            TextButton({ deleting = !deleting }) { Text(if (deleting) stringResource(R.string.done) else stringResource(R.string.delete_more)) }
        }
    }
    if (looks.isEmpty()) {
        Section(stringResource(R.string.your_scenes)) {
            Text(
                stringResource(R.string.scenes_hint),
                color = Muted,
            )
        }
    }
    Grid(looks, 150.dp) { look, modifier ->
        val name = look.title()
        PreviewCard(
            name,
            if (deleting) stringResource(R.string.tap_to_delete) else stringResource(R.string.at_brightness, (look.brightness * 100).toInt()),
            look == current, look.effect, look.copy(brightness = 1f), clock, battery, modifier,
            if (deleting) MaterialTheme.colorScheme.error else null,
        ) { if (deleting) store.removeLook(look) else onLook(look) }
    }
    if (looks.isEmpty()) deleting = false
    BackupSection(store)
}

@Composable
private fun CustomTab(store: LedStore, config: LedConfig, selection: Set<Int>, onSelect: (Set<Int>) -> Unit) {
    if (!config.effect.perRing && config.effect.kind != Kind.ZONES) {
        Section(config.title()) {
            Text(if (config.effect == Effect.CUSTOM) stringResource(R.string.edit_in_create) else stringResource(R.string.no_settings), color = Muted)
        }
    }
    if (config.effect.perRing) {
        Section(stringResource(R.string.rings)) {
            Segments(Rings.entries, config.rings, { stringResource(it.label) }) { rings -> store.update { it.copy(rings = rings) } }
            if (config.rings != Rings.BOTH) {
                Text(stringResource(R.string.other_ring_hint), color = Muted, style = MaterialTheme.typography.bodySmall)
            }
        }
    }

    if (config.effect.kind == Kind.ZONES) {
        Section(stringResource(R.string.kind_colors)) {
            Chips(SELECTIONS, { it.second == selection }, { stringResource(it.first) }) { onSelect(it.second) }
            val zones = config.zones.leds
            ColorEditor(selection, zones[selection.min()]) { color ->
                store.update { c ->
                    c.copy(zones = Frame(c.zones.leds.mapIndexed { i, old -> if (i in selection) color else old }))
                }
            }
            Text(stringResource(R.string.spread_palette), color = Muted, style = MaterialTheme.typography.labelLarge)
            PaletteRow(null) { palette ->
                store.update { c -> c.copy(zones = Frame.build { _, p -> palette[p % palette.size] }) }
            }
        }
    }

    if (config.effect.usesPoints) {
        Section(stringResource(R.string.light_dots)) {
            Segments((1..Frame.RING).toList(), config.points, { it.toString() }) { n -> store.update { it.copy(points = n) } }
            if (config.effect == Effect.POINTS) {
                Segments(Motion.entries, config.motion, { stringResource(it.label) }) { m -> store.update { it.copy(motion = m) } }
            }
            Text(stringResource(R.string.dots_hint), color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }

    if (config.effect.usesPalette) {
        Section(stringResource(R.string.palette)) {
            PaletteRow(config.palette) { palette -> store.update { it.copy(palette = palette) } }
            PaletteEditor(config.palette) { palette -> store.update { it.copy(palette = palette) } }
        }
    }


    Section(stringResource(R.string.app_border)) {
        val border by store.border.collectAsState()
        Segments(Border.entries, border, { stringResource(it.label) }, store::setBorder)
        if (border == Border.LEDS) {
            Text(stringResource(R.string.border_hint), color = Muted, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(CardColor)
            .padding(16.dp)
            .animateContentSize(),
        Arrangement.spacedBy(12.dp),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun EffectCard(
    effect: Effect,
    selected: Boolean,
    config: LedConfig,
    clock: LongState,
    battery: Int,
    modifier: Modifier,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val sample = remember(effect, config) {
        config.copy(effect = effect, brightness = 1f, speed = 0.7f, rings = Rings.BOTH)
    }
    StarredCard(stringResource(effect.label), stringResource(effect.hint), selected, sample, clock, battery, modifier, Modifier.fillMaxSize(), favorite, onFavorite, onClick)
}

@Composable
internal fun CreationCard(
    creation: Creation,
    selected: Boolean,
    config: LedConfig,
    clock: LongState,
    battery: Int,
    modifier: Modifier,
    cardModifier: Modifier,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    val sample = remember(creation, config.speed) {
        LedConfig(effect = Effect.CUSTOM, custom = creation, brightness = 1f, speed = config.speed)
    }
    val count = pluralStringResource(R.plurals.images, creation.steps.size, creation.steps.size)
    StarredCard(creation.name, count, selected, sample, clock, battery, modifier, cardModifier, favorite, onFavorite, onClick)
}

/** Carte d'effet ou de création avec son étoile, aussi commandée par le bouton Y. */
@Composable
private fun StarredCard(
    title: String,
    hint: String,
    selected: Boolean,
    sample: LedConfig,
    clock: LongState,
    battery: Int,
    modifier: Modifier,
    cardModifier: Modifier,
    favorite: Boolean,
    onFavorite: () -> Unit,
    onClick: () -> Unit,
) {
    Box(modifier) {
        PreviewCard(
            title, hint, selected, sample.effect, sample, clock, battery,
            cardModifier.onKeyEvent {
                val star = it.key == Key.ButtonY
                if (star && it.type == KeyEventType.KeyDown && it.nativeKeyEvent.repeatCount == 0) onFavorite()
                star
            },
            null, onClick,
        )
        // Au toucher seulement : à la croix, une étape de plus par carte serait pénible.
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .size(40.dp)
                .focusProperties { canFocus = false }
                .clip(CircleShape)
                .toggleable(favorite) { onFavorite() }
                .described(R.string.favorite_of, title)
                .padding(top = 9.dp, end = 9.dp),
            Alignment.TopEnd,
        ) { Star(favorite, 16.dp) }
    }
}

/** Étoile pleine et dorée, ou simple contour. */
@Composable
private fun Star(on: Boolean, size: Dp) {
    val scale by animateFloatAsState(if (on) 1f else 0.86f, label = "étoile")
    Canvas(Modifier.size(size)) {
        val radius = this.size.minDimension / 2 * scale
        val path = Path()
        for (i in 0 until 10) {
            val angle = -PI.toFloat() / 2 + i * PI.toFloat() / 5
            val r = if (i % 2 == 0) radius else radius * 0.45f
            val x = center.x + r * cos(angle)
            val y = center.y + r * sin(angle)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        if (on) drawPath(path, Color(0xFFFFC83D))
        else drawPath(path, Muted, style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
    }
}

@Composable
internal fun PreviewCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    effect: Effect,
    sample: LedConfig,
    clock: LongState,
    battery: Int,
    modifier: Modifier,
    outline: Color?,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "appui")
    val frame = {
        val now = clock.longValue
        // Hors capture, la carte « Écran » simule une image qui change.
        val screen = if (effect == Effect.SCREEN) Frame(List(Frame.SIZE) { Effects.sample(DEMO_COLORS, (now % 9000) / 9000f + it / 8f) }) else null
        Effects.frame(sample, now, battery, screen, if (effect.kind == Kind.REACTIVE) demoInput(now) else Input())
    }
    Column(
        modifier
            .focusRing(shape)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(CardColor)
            .border(2.dp, outline ?: if (selected) Accent else Raised, shape)
            .selectable(selected, touch, LocalIndication.current, onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxWidth().height(68.dp)) {
            val f = frame()
            val side = size.height * 0.86f
            val gap = 6.dp.toPx()
            for (ring in 0..1) {
                val center = Offset(size.width / 2 + (side + gap) / 2 * (ring * 2 - 1), size.height / 2)
                // Lueur projetée sur la carte par chaque anneau.
                val glow = average(f.ring(ring)).lit(0.34f)
                drawCircle(Brush.radialGradient(listOf(glow, Color.Transparent), center, side), side, center)
                translate(center.x - side / 2, center.y - side / 2) {
                    inset(0f, 0f, size.width - side, size.height - side) { ring(f.ring(ring), halo = false) }
                }
            }
        }
        Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), Arrangement.spacedBy(2.dp)) {
            Text(title, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = Muted, style = MaterialTheme.typography.bodySmall, maxLines = 2)
        }
    }
}

/** Manette imaginaire pour les aperçus : sticks qui tournent, un appui toutes les 700 ms. */
private fun demoInput(now: Long): Input {
    val angle = (now % 4000) / 4000f * 2 * PI.toFloat()
    val press = (now % 1400) / 1400f
    return Input(
        sticks = listOf(Stick(sin(angle), -cos(angle)), Stick(-sin(angle), -cos(angle))),
        triggers = listOf(abs(press * 2 - 1), 1 - abs(press * 2 - 1)),
        presses = List(3) { i ->
            val index = now / 700 - 2 + i
            Press(DEMO_BUTTONS[index.mod(DEMO_BUTTONS.size)], index * 700)
        },
        last = List(2) { side -> Press(if ((now / 1400) % 2 == side.toLong()) Button.EAST else Button.WEST, now / 1400 * 1400) },
        trail = List(Frame.SIZE) { i ->
            // Temps écoulé depuis le passage du stick imaginaire devant chaque LED.
            val led = (i % Frame.RING) * 90 - 45
            val turned = Math.toDegrees(angle.toDouble()).toFloat()
            now - ((if (i < Frame.RING) turned - led else turned + led).mod(360f) / 360 * 4000).toLong()
        },
        history = List(2) { side -> List(Frame.RING) { DEMO_BUTTONS[(now / 1400 - it + side).mod(DEMO_BUTTONS.size)] } },
        energy = (1 + sin(angle)) / 2,
        energyTimeMs = now,
    )
}

private val DEMO_BUTTONS = listOf(Button.UP, Button.SOUTH, Button.LEFT, Button.NORTH, Button.DOWN, Button.EAST)
private val DEMO_COLORS = listOf(0x2060FF, 0x30C060, 0xFFA030, 0xD03070)

@Composable
internal fun <T> Segments(options: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, option ->
            SegmentedButton(option == selected, { onSelect(option) }, SegmentedButtonDefaults.itemShape(i, options.size),
                Modifier.focusRing(CircleShape),
            ) {
                Text(label(option))
            }
        }
    }
}

@Composable
private fun <T> Chips(options: List<T>, selected: (T) -> Boolean, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { Chip(selected(it), label(it)) { onSelect(it) } }
    }
}

@Composable
internal fun Chip(selected: Boolean, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) =
    FilterChip(selected, onClick, { Text(label) }, modifier.focusRing(CircleShape), shape = CircleShape)

/** Palettes sans leur nom, sur une seule ligne, pour changer de couleurs sans quitter l'onglet. */
@Composable
private fun QuickPalettes(selected: List<Int>, onPick: (List<Int>) -> Unit) {
    // S'ouvre sur la palette en cours, même si elle est loin dans la liste.
    val step = with(LocalDensity.current) { 64.dp.roundToPx() }
    val start = (Palettes.all.indexOfFirst { it.colors == selected } - 1).coerceAtLeast(0) * step
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState(start)), Arrangement.spacedBy(8.dp)) {
        Palettes.all.forEach { palette ->
            val on = palette.colors == selected
            Box(
                Modifier
                    .size(56.dp, 44.dp)
                    .focusRing(CircleShape)
                    .clip(CircleShape)
                    .border(2.dp, if (on) Color.White else Color.Transparent, CircleShape)
                    .selectable(on) { onPick(palette.colors) }
                    .described(R.string.palette_named, stringResource(palette.name))
                    .padding(5.dp)
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(palette.colors.map { it.opaque() }))
            )
        }
    }
}

@Composable
private fun PaletteRow(selected: List<Int>?, onPick: (List<Int>) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Palettes.all.forEach { palette ->
            val shape = RoundedCornerShape(14.dp)
            Column(
                Modifier
                    .focusRing(shape)
                    .clip(shape)
                    .border(2.dp, if (palette.colors == selected) Accent else Color.Transparent, shape)
                    .clickable { onPick(palette.colors) }
                    .padding(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    Modifier.size(76.dp, 28.dp).clip(CircleShape)
                        .background(Brush.horizontalGradient(palette.colors.map { it.opaque() }))
                )
                Text(stringResource(palette.name), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun PaletteEditor(palette: List<Int>, onChange: (List<Int>) -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    val current = index.coerceAtMost(palette.size - 1)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        palette.forEachIndexed { i, color -> Swatch(color, i == current, stringResource(R.string.color_n, i + 1)) { index = i } }
        if (palette.size < Palettes.MAX) {
            FilledTonalIconButton(
                { onChange(palette + palette[current]); index = palette.size },
                Modifier.size(40.dp).described(R.string.add_color),
                colors = IconButtonDefaults.filledTonalIconButtonColors(Raised, Color.White),
            ) { Text("+") }
        }
        if (palette.size > Palettes.MIN) {
            FilledTonalIconButton(
                { onChange(palette.filterIndexed { i, _ -> i != current }) },
                Modifier.size(40.dp).described(R.string.remove_color),
                colors = IconButtonDefaults.filledTonalIconButtonColors(Raised, Color.White),
            ) { Text("−") }
        }
    }
    ColorEditor(current, palette[current]) { color ->
        onChange(palette.mapIndexed { i, old -> if (i == current) color else old })
    }
}

/** [key] identifie ce qui est modifié ; les curseurs se recalent quand elle change. */
@Composable
internal fun ColorEditor(key: Any, color: Int, onColor: (Int) -> Unit) {
    // La teinte est gardée ici : elle serait perdue en repassant par un blanc en RVB.
    var hue by remember(key) { mutableFloatStateOf(0f) }
    var saturation by remember(key) { mutableFloatStateOf(1f) }
    var sent by remember(key) { mutableStateOf<Int?>(null) }
    if (color != sent) { // couleur venue d'ailleurs : préréglage, palette, autre zone
        val hsv = FloatArray(3).also { AndroidColor.colorToHSV(color or (0xFF shl 24), it) }
        hue = hsv[0]
        saturation = hsv[1]
        sent = color
    }
    fun send() {
        val c = Effects.hsv(hue, saturation, 1f)
        sent = c
        onColor(c)
    }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SWATCHES.forEach { Swatch(it, it == color, stringResource(R.string.color_code, "%06X".format(it))) { onColor(it) } }
    }
    val hues = remember { List(7) { Effects.hsv(it * 60f, 1f, 1f).opaque() } }
    LabeledSlider(stringResource(R.string.hue), hue, 0f..360f, "${hue.toInt()}°", hues) { hue = it; send() }
    LabeledSlider(
        stringResource(R.string.saturation), saturation, 0f..1f, percent(saturation),
        listOf(Color.White, Effects.hsv(hue, 1f, 1f).opaque()),
    ) { saturation = it; send() }
}

@Composable
private fun Swatch(color: Int, selected: Boolean, description: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(44.dp)
            .focusRing(CircleShape)
            .clip(CircleShape)
            .border(2.dp, if (selected) Color.White else Color.Transparent, CircleShape)
            .selectable(selected, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(5.dp)
            .background(color.opaque(), CircleShape)
    )
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    text: String,
    track: List<Color>? = null,
    onChange: (Float) -> Unit,
) {
    val focus = LocalFocusManager.current
    // À la croix : gauche et droite règlent, haut et bas passent à l'élément voisin.
    val keys = Modifier.onPreviewKeyEvent { event ->
        val step = (range.endInclusive - range.start) / 20
        val action: () -> Unit = when (event.key) {
            Key.DirectionLeft -> ({ onChange((value - step).coerceIn(range)) })
            Key.DirectionRight -> ({ onChange((value + step).coerceIn(range)) })
            Key.DirectionUp -> ({ if (!focus.moveFocus(FocusDirection.Up)) focus.moveFocus(FocusDirection.Previous) })
            Key.DirectionDown -> ({ if (!focus.moveFocus(FocusDirection.Down)) focus.moveFocus(FocusDirection.Next) })
            else -> return@onPreviewKeyEvent false
        }
        if (event.type == KeyEventType.KeyDown) action()
        true
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(88.dp), style = MaterialTheme.typography.bodyMedium)
        Slider(
            value, onChange,
            Modifier.weight(1f).focusRing(CircleShape).then(keys).semantics { contentDescription = label },
            valueRange = range,
            thumb = {
                Box(Modifier.size(24.dp).background(Color.White, CircleShape).border(5.dp, CardColor.copy(alpha = 0.35f), CircleShape))
            },
            track = {
                val fraction = (value - range.start) / (range.endInclusive - range.start)
                Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(Raised)) {
                    if (track != null) Box(Modifier.fillMaxSize().background(Brush.horizontalGradient(track)))
                    else Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(Accent, CircleShape))
                }
            },
        )
        Text(text, Modifier.width(60.dp).padding(start = 12.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
    }
}
