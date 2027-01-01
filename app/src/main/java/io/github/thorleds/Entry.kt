package io.github.thorleds

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Relance le pilotage au démarrage de la console et après une mise à jour de l'application. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_MY_PACKAGE_REPLACED
        ) {
            LedService.sync(context)
        }
    }
}

/** Tuile des réglages rapides : active ou désactive le pilotage. */
class LedTileService : TileService() {
    override fun onStartListening() = refresh()

    override fun onClick() {
        val config = LedStore.get(this).config.value
        if (!config.active && config.effect == Effect.SCREEN) {
            openApp() // Android redemande l'accord de capture à chaque fois
            return
        }
        LedService.setActive(this, !config.active)
        refresh()
    }

    @Suppress("DEPRECATION")
    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java)
            .setAction(MainActivity.ACTION_FOLLOW_SCREEN)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 1, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            startActivityAndCollapse(intent)
        }
    }

    private fun refresh() {
        qsTile?.apply {
            state = if (LedStore.get(this@LedTileService).config.value.active) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }
}
