package io.github.thorleds

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.LongState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.util.UUID

/** Onglet « Créer » : la liste des créations, ou l'éditeur de l'une d'elles. */
@Composable
internal fun CreateTab(
    store: LedStore,
    config: LedConfig,
    clock: LongState,
    battery: Int,
    editing: String?,
    onEdit: (String?) -> Unit,
    /** Curseur de vitesse à montrer ici, quand il n'y a pas la place en haut. */
    speedHere: Boolean,
    onPlay: (Creation) -> Unit,
) {
    val creations by store.creations.collectAsState()
    val starred by store.favoriteCreations.collectAsState()
    val open = creations.find { it.id == editing }
    if (open != null) return Editor(store, config, clock, open, speedHere, onPlay) { onEdit(null) }

    val newName = stringResource(R.string.creation_n, creations.size + 1)
    fun create(make: (String, String) -> Creation) {
        val creation = make(UUID.randomUUID().toString(), newName)
        store.saveCreation(creation)
        onPlay(creation)
        onEdit(creation.id)
    }
    Section(stringResource(R.string.create_effect)) {
        Text(stringResource(R.string.create_hint), color = Muted)
        if (creations.size < Creation.MAX_COUNT) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ create(Creation::example) }, Modifier.focusRing(CircleShape)) { Text(stringResource(R.string.from_example)) }
                TextButton(
                    { create { id, name -> Creation(id, name, listOf(Creation.BLACK)) } }, Modifier.focusRing(CircleShape),
                ) { Text(stringResource(R.string.from_scratch)) }
            }
        } else {
            Text(stringResource(R.string.too_many_creations, Creation.MAX_COUNT), color = Muted)
        }
    }
    Grid(creations, 150.dp) { creation, modifier ->
        val playing = config.effect == Effect.CUSTOM && config.custom?.id == creation.id
        Column(modifier) {
            CreationCard(
                creation, playing, config, clock, battery, Modifier, Modifier.fillMaxWidth(),
                creation.id in starred, { store.toggleFavorite(creation) },
            ) { onPlay(creation) }
            TextButton(
                { onPlay(creation); onEdit(creation.id) },
                Modifier.focusRing(CircleShape).described(R.string.edit_named, creation.name),
            ) { Text(stringResource(R.string.edit)) }
        }
    }
}

@Composable
private fun Editor(
    store: LedStore,
    config: LedConfig,
    clock: LongState,
    creation: Creation,
    speedHere: Boolean,
    onPlay: (Creation) -> Unit,
    onClose: () -> Unit,
) {
    val preview by store.preview.collectAsState()
    val playing = preview == null
    var step by rememberSaveable(creation.id) { mutableIntStateOf(0) }
    val current = step.coerceIn(creation.steps.indices)
    val frame = creation.steps[current]
    var color by rememberSaveable { mutableIntStateOf(0xFF0040) }
    var erasing by rememberSaveable { mutableStateOf(false) }
    var undo by remember(creation.id) { mutableStateOf(emptyList<List<Frame>>()) }
    var deleting by remember(creation.id) { mutableStateOf(false) }

    // En quittant l'éditeur, les anneaux reprennent l'animation.
    DisposableEffect(creation.id) { onDispose { store.preview.value = null } }

    /** Montre l'image sur les anneaux, à l'arrêt. */
    fun show(index: Int, source: Creation = creation) {
        step = index
        store.preview.value = source.steps[index]
    }

    fun change(next: Creation, index: Int = current) {
        undo = (undo + listOf(creation.steps)).takeLast(30)
        store.saveCreation(next)
        show(index, next)
    }

    fun paint(next: Frame) = change(creation.copy(steps = creation.steps.mapIndexed { i, old -> if (i == current) next else old }))
    fun insert(next: Frame) = change(
        creation.copy(steps = creation.steps.take(current + 1) + next + creation.steps.drop(current + 1)), current + 1,
    )

    Section(stringResource(R.string.animation)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                { if (playing) show(current) else { store.preview.value = null; onPlay(creation) } }, Modifier.focusRing(CircleShape),
            ) { Text(if (playing) stringResource(R.string.pause) else stringResource(R.string.play)) }
            TextButton(
                {
                    // Le nom et le mode de lecture ne sont pas concernés.
                    val last = creation.copy(steps = undo.last())
                    undo = undo.dropLast(1)
                    store.saveCreation(last)
                    show(current.coerceAtMost(last.steps.size - 1), last)
                },
                Modifier.focusRing(CircleShape), enabled = undo.isNotEmpty(),
            ) { Text(stringResource(R.string.undo)) }
            TextButton(onClose, Modifier.focusRing(CircleShape)) { Text(stringResource(R.string.done)) }
        }
        Timeline(creation, if (playing) null else current, clock, config.speed) { show(it) }
        Text(stringResource(R.string.paint_hint), color = Muted, style = MaterialTheme.typography.bodySmall)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(20.dp, Alignment.CenterHorizontally)) {
            for (side in 0..1) PaintRing(frame.ring(side), side, Modifier.weight(1f, fill = false).widthIn(max = 150.dp)) { p ->
                val led = side * Frame.RING + p
                val brush = if (erasing) 0 else color
                // Repeindre avec la même couleur éteint la LED.
                paint(Frame(frame.leds.mapIndexed { i, old -> if (i != led) old else if (old == brush) 0 else brush }))
            }
        }
    }

    Section(stringResource(R.string.brush)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip(erasing, stringResource(R.string.eraser)) { erasing = !erasing }
            Tool(stringResource(R.string.fill_all)) { paint(Frame(color, color)); erasing = false }
            Tool(stringResource(R.string.clear_all)) { paint(Creation.BLACK) }
            Tool(stringResource(R.string.mirror)) { paint(Creation.mirrored(frame)) }
        }
        ColorEditor("pinceau", color) { color = it; erasing = false }
    }

    Section(stringResource(R.string.image_of, current + 1, creation.steps.size)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val room = creation.steps.size < Creation.MAX_STEPS
            Tool(stringResource(R.string.add_copy), room) { insert(frame) }
            Tool(stringResource(R.string.add_turned), room) { insert(Creation.turned(frame)) }
            Tool(stringResource(R.string.add_empty), room) { insert(Creation.BLACK) }
            Tool(stringResource(R.string.move_before), current > 0) { change(creation.copy(steps = creation.steps.swapped(current, current - 1)), current - 1) }
            Tool(stringResource(R.string.move_after), current < creation.steps.size - 1) {
                change(creation.copy(steps = creation.steps.swapped(current, current + 1)), current + 1)
            }
            Tool(stringResource(R.string.remove), creation.steps.size > 1) {
                change(creation.copy(steps = creation.steps.filterIndexed { i, _ -> i != current }), (current - 1).coerceAtLeast(0))
            }
        }
        if (creation.steps.size >= Creation.MAX_STEPS) Text(stringResource(R.string.too_many_images, Creation.MAX_STEPS), color = Muted)
    }

    Section(stringResource(R.string.playback)) {
        if (speedHere) SpeedSlider(store, config)
        Segments(listOf(true, false), creation.smooth, { if (it) stringResource(R.string.smooth) else stringResource(R.string.sharp) }) { store.saveCreation(creation.copy(smooth = it)) }
        Segments(listOf(false, true), creation.bounce, { if (it) stringResource(R.string.back_and_forth) else stringResource(R.string.loop) }) {
            store.saveCreation(creation.copy(bounce = it))
        }
    }

    Section(stringResource(R.string.name)) {
        var name by remember(creation.id) { mutableStateOf(creation.name) }
        LaunchedEffect(name) { if (name.isNotBlank() && name != creation.name) store.saveCreation(creation.copy(name = name)) }
        OutlinedTextField(name, { name = Creation.cleanName(it) }, Modifier.fillMaxWidth(), singleLine = true)
        TextButton(
            { if (deleting) { store.removeCreation(creation); onClose() } else deleting = true }, Modifier.focusRing(CircleShape),
        ) {
            Text(if (deleting) stringResource(R.string.delete_again) else stringResource(R.string.delete_creation), color = MaterialTheme.colorScheme.error)
        }
    }
}

private fun List<Frame>.swapped(a: Int, b: Int) = toMutableList().also { it[a] = this[b]; it[b] = this[a] }

@Composable
private fun Tool(label: String, enabled: Boolean = true, onClick: () -> Unit) =
    TextButton(onClick, Modifier.focusRing(CircleShape), enabled = enabled) { Text(label) }

/** Une vignette par image ; un trait suit celle qui est jouée. */
@Composable
private fun Timeline(creation: Creation, selected: Int?, clock: LongState, speed: Float, onSelect: (Int) -> Unit) {
    val accent = Accent
    val shape = RoundedCornerShape(14.dp)
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        creation.steps.forEachIndexed { i, step ->
            Canvas(
                Modifier
                    .size(84.dp, 52.dp)
                    .focusRing(shape)
                    .clip(shape)
                    .background(Raised)
                    .border(2.dp, if (i == selected) Accent else Color.Transparent, shape)
                    .selectable(i == selected) { onSelect(i) }
                    .described(R.string.image_n, i + 1)
            ) {
                val side = size.height * 0.72f
                val left = (size.width - side * 2) / 2
                val top = size.height * 0.1f
                for (ring in 0..1) {
                    val x = left + ring * side
                    inset(x, top, size.width - x - side, size.height - top - side) { ring(step.ring(ring), halo = false) }
                }
                if (selected == null && creation.stepAt(clock.longValue, speed) == i) {
                    val width = size.width * 0.5f
                    drawRoundRect(accent, Offset((size.width - width) / 2, size.height - 6.dp.toPx()), Size(width, 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                }
            }
        }
    }
}

/** Grand anneau dont chaque quart se touche, ou se choisit à la croix. */
@Composable
private fun PaintRing(leds: List<Int>, side: Int, modifier: Modifier, onLed: (Int) -> Unit) {
    Box(modifier.aspectRatio(1f)) {
        Canvas(Modifier.fillMaxSize()) { ring(leds, halo = true) }
        Column {
            for (row in listOf(listOf(Frame.TL, Frame.TR), listOf(Frame.BL, Frame.BR))) {
                Row(Modifier.weight(1f)) {
                    for (p in row) {
                        Box(
                            Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .focusRing(RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onLed(p) }
                                .described(if (side == 0) R.string.led_left else R.string.led_right, stringResource(PLACES[p]))
                        )
                    }
                }
            }
        }
    }
}

private val PLACES = listOf(R.string.place_tl, R.string.place_tr, R.string.place_br, R.string.place_bl)
