package io.github.thorleds

import android.content.Context
import android.content.SharedPreferences
import androidx.annotation.StringRes
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.util.UUID

enum class Border(@param:StringRes val label: Int) {
    LEDS(R.string.border_leds), RAINBOW(R.string.effect_rainbow), NONE(R.string.border_none)
}

/** Source unique des réglages, partagée par l'écran, la tuile et le service. */
class LedStore private constructor(private val prefs: SharedPreferences) {

    private val state = MutableStateFlow(load())
    val config: StateFlow<LedConfig> = state

    /** false quand aucune voie d'accès aux LED ne fonctionne sur l'appareil. */
    val supported = MutableStateFlow(true)

    private val savedLooks = MutableStateFlow(
        prefs.getString("looks", null).orEmpty().lines().mapNotNull(Looks::decode)
    )
    val looks: StateFlow<List<LedConfig>> = savedLooks

    /** Ajoute l'ambiance actuelle en tête, sauf si elle existe déjà. */
    fun saveLook() {
        val look = state.value.copy(active = false)
        setLooks((listOf(look) + savedLooks.value).distinct().take(Looks.MAX))
    }

    fun removeLook(look: LedConfig) = setLooks(savedLooks.value - look)

    private fun setLooks(looks: List<LedConfig>) {
        savedLooks.value = looks
        prefs.edit().putString("looks", looks.joinToString("\n", transform = Looks::encode)).apply()
    }

    private val creationState = MutableStateFlow(
        prefs.getString("creations", null).orEmpty().lines().mapNotNull(Creation::decode)
    )
    val creations: StateFlow<List<Creation>> = creationState

    /** Image de l'éditeur montrée à l'arrêt sur les anneaux ; null pour jouer l'effet. */
    val preview = MutableStateFlow<Frame?>(null)

    /** Ajoute la création, ou remplace sa version précédente, y compris si elle est en train d'être jouée. */
    fun saveCreation(creation: Creation) {
        val list = creationState.value
        setCreations(
            if (list.any { it.id == creation.id }) list.map { if (it.id == creation.id) creation else it } else list + creation
        )
        if (state.value.custom?.id == creation.id) update { it.copy(custom = creation) }
    }

    fun removeCreation(creation: Creation) {
        if (creation.id in favoriteCreations.value) toggleFavorite(creation)
        setCreations(creationState.value.filter { it.id != creation.id })
        if (state.value.custom?.id == creation.id) {
            update { it.copy(custom = null, effect = if (it.effect == Effect.CUSTOM) Effect.STATIC else it.effect) }
        }
    }

    private fun setCreations(list: List<Creation>) {
        creationState.value = list
        prefs.edit().putString("creations", list.joinToString("\n") { it.encode() }).apply()
    }

    /** Effets marqués d'une étoile, dans l'ordre d'ajout. */
    private val favoriteState = MutableStateFlow(
        prefs.getString("favorites", null).orEmpty().split(",").mapNotNull { name -> Effect.entries.find { it.name == name } }
    )
    val favorites: StateFlow<List<Effect>> = favoriteState

    fun toggleFavorite(effect: Effect) {
        val list = favoriteState.value.let { if (effect in it) it - effect else it + effect }
        setFavorites(list)
    }

    private fun setFavorites(list: List<Effect>) {
        favoriteState.value = list
        prefs.edit().putString("favorites", list.joinToString(",") { it.name }).apply()
    }

    /** Identifiants des créations marquées d'une étoile. */
    private val favoriteCreationState = MutableStateFlow(
        prefs.getString("favoriteCreations", null).orEmpty().split(",").filter { it.isNotEmpty() }
    )
    val favoriteCreations: StateFlow<List<String>> = favoriteCreationState

    fun toggleFavorite(creation: Creation) {
        val list = favoriteCreationState.value.let { if (creation.id in it) it - creation.id else it + creation.id }
        setFavoriteCreations(list)
    }

    private fun setFavoriteCreations(list: List<String>) {
        favoriteCreationState.value = list
        prefs.edit().putString("favoriteCreations", list.joinToString(",")).apply()
    }

    fun backup() = Backup(creations.value, looks.value, favorites.value, favoriteCreations.value)

    /** Ajoute le contenu d'une sauvegarde à ce qui existe déjà. */
    fun restore(other: Backup): Backup.Merge {
        val merge = backup().plus(other) { UUID.randomUUID().toString() }
        setCreations(merge.result.creations)
        setLooks(merge.result.looks)
        setFavorites(merge.result.favorites)
        setFavoriteCreations(merge.result.starred)
        return merge
    }

    /** Secondes entre deux tirages du mode aléatoire ; 0 quand il est arrêté. */
    private val shuffleState = MutableStateFlow(prefs.getInt("shuffle", 0))
    val shuffle: StateFlow<Int> = shuffleState

    /** Réglages d'avant le mode aléatoire, pour pouvoir y revenir. */
    private val beforeState = MutableStateFlow(prefs.getString("before", null)?.let(Looks::decode))
    val beforeShuffle: StateFlow<LedConfig?> = beforeState

    /** Augmente juste avant chaque tirage. */
    val shuffleCount = MutableStateFlow(0)

    @Synchronized
    fun setShuffle(seconds: Int) {
        if (seconds > 0 && shuffleState.value == 0) setBefore(state.value.copy(active = false))
        shuffleState.value = seconds
        prefs.edit().putInt("shuffle", seconds).apply()
    }

    /** Ne tirer que parmi les favoris, tant qu'il y en a. */
    private val shuffleFavoritesState = MutableStateFlow(prefs.getBoolean("shuffleFavorites", false))
    val shuffleFavorites: StateFlow<Boolean> = shuffleFavoritesState

    fun setShuffleFavorites(on: Boolean) {
        shuffleFavoritesState.value = on
        prefs.edit().putBoolean("shuffleFavorites", on).apply()
    }

    /** Contour lumineux de l'application. */
    private val borderState = MutableStateFlow(Border.entries.find { it.name == prefs.getString("border", null) } ?: Border.LEDS)
    val border: StateFlow<Border> = borderState

    fun setBorder(border: Border) {
        borderState.value = border
        prefs.edit().putString("border", border.name).apply()
    }

    fun forgetBefore() = setBefore(null)

    private fun setBefore(config: LedConfig?) {
        beforeState.value = config
        prefs.edit().putString("before", config?.let(Looks::encode)).apply()
    }

    fun shuffleNow() {
        shuffleCount.update { it + 1 }
        val drawn = creations.value.filter { it.visible }
        val effects = Shuffle.usable(favorites.value)
        val starred = drawn.filter { it.id in favoriteCreations.value }
        val onlyFavorites = shuffleFavorites.value && (effects.isNotEmpty() || starred.isNotEmpty())
        update {
            if (onlyFavorites) Shuffle.next(it, pool = effects, creations = starred, even = true)
            else Shuffle.next(it, creations = drawn)
        }
    }

    /** Couleurs de l'écran en direct ; null quand la capture est arrêtée. */
    val screen = MutableStateFlow<Frame?>(null)

    /** État de la manette ; null tant qu'elle n'est pas suivie ou pas trouvée. */
    val input = MutableStateFlow<Input?>(null)

    /** null : en cours ; "" : chaque LED est commandée ; sinon, pourquoi ce n'est pas le cas. */
    val ringProblem = MutableStateFlow<String?>(null)

    /** Incrémenté pour demander une nouvelle tentative. */
    val ringRetry = MutableStateFlow(0)

    @Synchronized
    fun update(change: (LedConfig) -> LedConfig) {
        val c = change(state.value)
        state.value = c
        prefs.edit()
            .putBoolean("active", c.active)
            .putString("effect", c.effect.name)
            .putString("zones", encode(c.zones.leds))
            .putString("palette", encode(c.palette))
            .putString("rings", c.rings.name)
            .putInt("points", c.points)
            .putString("motion", c.motion.name)
            .putFloat("brightness", c.brightness)
            .putFloat("speed", c.speed)
            .putString("custom", c.custom?.encode())
            .apply()
    }

    private fun load(): LedConfig {
        val d = LedConfig()
        // « left » et « right » viennent de la version 1.0, qui n'avait qu'une couleur par anneau.
        val saved = decode(prefs.getString("zones", null))
        val zones = when (saved?.size) {
            Frame.SIZE -> Frame(saved)
            // Version 2.0 : haut et bas de chaque anneau.
            4 -> Frame.build { side, p -> saved[side * 2 + if (p == Frame.TL || p == Frame.TR) 0 else 1] }
            else -> Frame(prefs.getInt("left", d.zones.leds[0]), prefs.getInt("right", d.zones.leds[4]))
        }
        return LedConfig(
            active = prefs.getBoolean("active", d.active),
            effect = Effect.entries.find { it.name == prefs.getString("effect", null) } ?: d.effect,
            zones = zones,
            palette = decode(prefs.getString("palette", null))
                ?.takeIf { it.size in Palettes.MIN..Palettes.MAX } ?: d.palette,
            points = prefs.getInt("points", d.points).coerceIn(1, Frame.RING),
            motion = Motion.entries.find { it.name == prefs.getString("motion", null) } ?: d.motion,
            rings = Rings.entries.find { it.name == prefs.getString("rings", null) } ?: d.rings,
            brightness = prefs.getFloat("brightness", d.brightness),
            speed = prefs.getFloat("speed", d.speed),
            custom = prefs.getString("custom", null)?.let(Creation::decode),
        )
    }

    private fun encode(colors: List<Int>) = colors.joinToString(",")
    private fun decode(text: String?) =
        text?.split(",")?.mapNotNull { it.toIntOrNull() }

    companion object {
        @Volatile private var instance: LedStore? = null

        fun get(context: Context): LedStore = instance ?: synchronized(this) {
            instance ?: LedStore(
                context.applicationContext.getSharedPreferences("leds", Context.MODE_PRIVATE)
            ).also { instance = it }
        }
    }
}
