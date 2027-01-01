package io.github.thorleds

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.IBinder
import android.os.Parcel
import android.provider.Settings
import android.util.Log
import java.io.File
import java.io.IOException

/**
 * Accès aux LED du Thor. Deux voies :
 * - [RingLink], qui commande les 4 LED de chaque anneau séparément ;
 * - en repli, les fichiers du pilote AYN, qui colorent chaque anneau d'un bloc. Ils sont écrits
 *   directement ou, si le firmware le refuse, par PServerBinder, le service système d'AYN.
 *
 * À n'appeler que depuis un seul thread (celui de [LedService]).
 */
class LedDriver(private val context: Context) {

    var usesService = false
        private set
    private var lastFrame: Frame? = null
    private var wake = true

    val rings = RingLink(context, ::runAsSystem)
    private val pServer: IBinder? by lazy { findPServer() }

    /** (Ré)active les anneaux et oublie la dernière image, pour forcer une réécriture complète. */
    fun enable(): Boolean {
        lastFrame = null
        wake = true
        return write(listOf(LEFT to "enable", RIGHT to "enable").map { (d, n) -> "$d/$n" to "1" })
    }

    /** [colors] : couleurs telles qu'à l'écran. */
    fun show(colors: Frame): Boolean {
        val frame = colors.map(Effects::ledColor)
        if (rings.connected) {
            if (frame == lastFrame && !wake) return true
            if (rings.show(frame, wake)) {
                lastFrame = frame
                wake = false
                return true
            }
            lastFrame = null // liaison perdue : on repasse par les fichiers AYN
        }
        return showWhole(Effects.single(frame))
    }

    private fun showWhole(frame: Frame): Boolean {
        if (frame == lastFrame) return true
        val previous = lastFrame
        val values = listOf(LEFT, RIGHT).mapIndexedNotNull { side, dir ->
            val color = frame.ring(side)[0]
            if (previous != null && previous.ring(side) == frame.ring(side)) null
            else "$dir/brightness" to Effects.driverValue(color)
        }
        return write(values).also { if (it) lastFrame = frame }
    }

    /** Rend la main aux réglages AYN, lus dans les clés système d'Odin Settings. */
    fun restoreSystem() {
        val resolver = context.contentResolver
        val enabled = Settings.System.getString(resolver, KEY_ENABLED)?.split(",")
        val colors = Settings.System.getString(resolver, KEY_COLORS)?.split(",")
        val level = Settings.System.getString(resolver, KEY_BRIGHTNESS)?.toFloatOrNull() ?: 0.5f
        fun color(i: Int): Int {
            val parsed = colors?.getOrNull(i)?.let { runCatching { Color.parseColor(it.trim()) }.getOrNull() }
            return Effects.scale((parsed ?: DEFAULT_COLOR) and 0xFFFFFF, level)
        }
        rings.close()
        lastFrame = null
        showWhole(Frame(color(0), color(1)))
        write(listOf(LEFT, RIGHT).mapIndexed { i, dir ->
            "$dir/enable" to if (enabled?.getOrNull(i)?.trim() == "1") "1" else "0"
        })
    }

    private fun write(values: List<Pair<String, String>>): Boolean {
        if (values.isEmpty()) return true
        if (!usesService) {
            try {
                values.forEach { (path, value) -> File(path).writeText(value) }
                return true
            } catch (e: IOException) {
                Log.w(TAG, "Écriture directe refusée, passage par PServerBinder", e)
                if (pServer == null) return false
                usesService = true
            }
        }
        // Les valeurs sont toutes générées par l'application : rien à échapper ici.
        // Une commande par valeur, car le service tronque les commandes trop longues.
        return values.all { (path, value) -> runAsSystem("echo $value > $path") }
    }

    private fun runAsSystem(command: String): Boolean {
        val binder = pServer ?: return false
        val data = Parcel.obtain()
        return try {
            data.writeStringArray(arrayOf(command, "1"))
            binder.transact(0, data, null, IBinder.FLAG_ONEWAY)
        } catch (e: Exception) {
            Log.w(TAG, "Échec de PServerBinder", e)
            false
        } finally {
            data.recycle()
        }
    }

    @SuppressLint("PrivateApi", "DiscouragedPrivateApi")
    private fun findPServer(): IBinder? = runCatching {
        Class.forName("android.os.ServiceManager")
            .getDeclaredMethod("getService", String::class.java)
            .invoke(null, "PServerBinder") as? IBinder
    }.getOrNull()

    companion object {
        private const val TAG = "ThorLeds"
        private const val LEFT = "/sys/class/sn3112l/led"
        private const val RIGHT = "/sys/class/sn3112r/led"
        private const val DEFAULT_COLOR = 0x2BE0D8

        const val KEY_COLORS = "joystick_led_light_picker_color"
        const val KEY_ENABLED = "joystick_light_enabled"
        const val KEY_BRIGHTNESS = "led_light_brightness_percent"
        val SYSTEM_KEYS = listOf(KEY_COLORS, KEY_ENABLED, KEY_BRIGHTNESS)
    }
}
