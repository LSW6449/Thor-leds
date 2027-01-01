package io.github.thorleds

import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.graphics.PixelFormat
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** Calculs purs : de l'image aux couleurs des LED. */
object ScreenColors {

    /** L'image est découpée en 4 colonnes et 2 rangées, une case par LED. Pixels en RGBA 8888. */
    fun analyze(pixels: ByteBuffer, width: Int, height: Int, rowStride: Int): Frame {
        // Par LED : rouge, vert, bleu pondérés, puis poids total.
        val sums = Array(Frame.SIZE) { LongArray(4) }
        for (y in 0 until height) for (x in 0 until width) {
            val i = y * rowStride + x * 4
            val r = pixels.get(i).toInt() and 0xFF
            val g = pixels.get(i + 1).toInt() and 0xFF
            val b = pixels.get(i + 2).toInt() and 0xFF
            // Les pixels vifs comptent plus que les gris et les bandes noires, sinon tout finit en marron.
            val chroma = max(r, max(g, b)) - min(r, min(g, b))
            val weight = 16L + chroma * chroma / 8
            val s = sums[led(x * 4 / width, y * 2 / height)]
            s[0] += r * weight
            s[1] += g * weight
            s[2] += b * weight
            s[3] += weight
        }
        return Frame(sums.map { s ->
            saturate((s[0] / s[3]).toInt(), (s[1] / s[3]).toInt(), (s[2] / s[3]).toInt())
        })
    }

    private fun led(column: Int, row: Int): Int {
        val right = column % 2 == 1
        val position = if (row == 0) (if (right) Frame.TR else Frame.TL) else (if (right) Frame.BR else Frame.BL)
        return column / 2 * Frame.RING + position
    }

    /** Éloigne chaque canal du gris : les LED délavent les couleurs par rapport à l'écran. */
    private fun saturate(r: Int, g: Int, b: Int): Int {
        val grey = (r + g + b) / 3f
        fun channel(v: Int) = (grey + (v - grey) * 1.6f).roundToInt().coerceIn(0, 255)
        return (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }
}

/** Fait glisser les couleurs vers leur cible ; en flottants, pour toujours finir par l'atteindre. */
class Smoother {
    private val values = FloatArray(Frame.SIZE * 3)

    fun step(target: Frame, amount: Float): Frame {
        val colors = target.leds
        for (i in values.indices) {
            val goal = (colors[i / 3] shr (16 - 8 * (i % 3))) and 0xFF
            values[i] += (goal - values[i]) * amount
        }
        return Frame(List(Frame.SIZE) {
            (values[it * 3].roundToInt() shl 16) or
                (values[it * 3 + 1].roundToInt() shl 8) or
                values[it * 3 + 2].roundToInt()
        })
    }
}

/**
 * Recopie l'écran principal dans une image minuscule. Rien n'est enregistré ni envoyé :
 * seules huit couleurs moyennes en sortent.
 *
 * Entre deux images la surface est détachée, pour que le système ne recompose pas la
 * copie à 120 Hz pendant un jeu. Tout se passe sur le thread de [handler].
 */
class ScreenCapture(
    private val projection: MediaProjection,
    private val handler: Handler,
    private val onStopped: () -> Unit,
) {
    var colors: Frame? = null
        private set

    private val reader = ImageReader.newInstance(WIDTH, HEIGHT, PixelFormat.RGBA_8888, 2)
    private var display: VirtualDisplay? = null
    private var released = false
    private val resume = Runnable { display?.surface = reader.surface }

    private val callback = object : MediaProjection.Callback() {
        override fun onStop() {
            if (released) return
            release()
            onStopped()
        }
    }

    fun start() {
        projection.registerCallback(callback, handler)
        reader.setOnImageAvailableListener({
            if (released) return@setOnImageAvailableListener
            it.acquireLatestImage()?.use { image ->
                val plane = image.planes[0]
                colors = ScreenColors.analyze(plane.buffer, WIDTH, HEIGHT, plane.rowStride)
            }
            display?.surface = null
            handler.removeCallbacks(resume)
            handler.postDelayed(resume, SAMPLE_MS)
        }, handler)
        display = projection.createVirtualDisplay(
            "thor-leds", WIDTH, HEIGHT, 160,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader.surface, null, handler,
        )
    }

    fun stop() {
        if (released) return
        release()
        projection.stop()
    }

    private fun release() {
        released = true
        handler.removeCallbacks(resume)
        projection.unregisterCallback(callback)
        display?.release()
        reader.close()
    }

    private companion object {
        const val WIDTH = 64
        const val HEIGHT = 36
        const val SAMPLE_MS = 60L
    }
}
