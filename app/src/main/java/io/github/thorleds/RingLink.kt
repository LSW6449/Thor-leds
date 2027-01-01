package io.github.thorleds

import android.content.Context
import android.net.LocalSocket
import android.net.LocalSocketAddress
import android.os.Process
import android.util.Log
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import kotlin.concurrent.thread

/**
 * Liaison avec le programme natif (native/thorleds.c), qui commande chaque LED séparément.
 * À n'utiliser que depuis le thread des LED.
 */
class RingLink(private val context: Context, private val run: (String) -> Boolean) {

    private val socketName = "${context.packageName}.leds"
    private val log = File(context.filesDir, "rings.log")
    private var socket: LocalSocket? = null
    private var reader: Thread? = null

    private var following = false

    val connected get() = socket != null

    /** Lance le programme ; il faut ensuite appeler [connect] jusqu'à ce qu'il soit prêt. */
    fun launch(): Boolean = try {
        val program = File(context.applicationInfo.nativeLibraryDir, "libthorleds.so")
        log.writeText("")
        // Passer par un script : le service AYN tronque les commandes au-delà d'environ 180 caractères.
        val script = File(context.filesDir, "rings.sh")
        script.writeText("exec '$program' $socketName ${Process.myUid()} > '$log' 2>&1\n")
        program.exists() && run("sh $script < /dev/null > /dev/null 2>&1 &")
    } catch (e: IOException) {
        Log.w(TAG, "Lancement impossible", e)
        false
    }

    fun connect(): Boolean {
        val candidate = LocalSocket()
        return try {
            candidate.connect(LocalSocketAddress(socketName, LocalSocketAddress.Namespace.ABSTRACT))
            socket = candidate
            following = false
            true
        } catch (_: IOException) {
            candidate.close()
            false
        }
    }

    /** [wake] : réveille aussi les puces, après l'allumage de l'écran par exemple. */
    fun show(frame: Frame, wake: Boolean): Boolean = send(if (wake) 'W' else 'F', Channels.encode(frame))

    /**
     * Suit ou non la manette. [onState] reçoit chaque nouvel état brut, sur un thread à part,
     * jusqu'à la fermeture de la liaison.
     */
    fun follow(on: Boolean, onState: (ByteArray) -> Unit) {
        val target = socket ?: return
        if (on == following) return
        val options = ByteArray(Channels.COUNT).also { it[0] = if (on) 1 else 0 }
        if (!send('I', options)) return
        following = on
        if (on && reader?.isAlive != true) {
            reader = thread(name = "manette", isDaemon = true) {
                try {
                    val stream = DataInputStream(target.inputStream)
                    while (true) onState(ByteArray(InputTracker.MESSAGE_SIZE).also(stream::readFully))
                } catch (_: IOException) {
                    // Liaison fermée.
                }
            }
        }
    }

    /** N'écrit plus rien jusqu'à la prochaine image : AYN gère les LED écran éteint. */
    fun pause() {
        if (connected) send('S', ByteArray(Channels.COUNT))
    }

    fun close() {
        try {
            socket?.shutdownInput() // débloque le thread de lecture
        } catch (_: IOException) {
        }
        try {
            socket?.close()
        } catch (_: IOException) {
        }
        socket = null
        reader = null
    }

    /** Dernière ligne écrite par le programme, pour expliquer un échec. */
    fun lastLog(): String? = runCatching { log.readLines().lastOrNull { it.isNotBlank() } }.getOrNull()

    private fun send(type: Char, colors: ByteArray): Boolean {
        val target = socket ?: return false
        return try {
            target.outputStream.write(byteArrayOf(type.code.toByte()) + colors)
            true
        } catch (e: IOException) {
            Log.w(TAG, "Programme natif déconnecté : ${lastLog()}", e)
            close()
            false
        }
    }

    private companion object {
        const val TAG = "ThorLeds"
    }
}
