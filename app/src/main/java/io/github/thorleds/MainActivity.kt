package io.github.thorleds

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {

    private val store by lazy { LedStore.get(this) }
    private var tab by mutableStateOf(Tab.EFFECTS)

    private val askNotifications = registerForActivityResult(ActivityResultContracts.RequestPermission()) {}
    private val askCapture = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        val consent = it.data
        if (it.resultCode == Activity.RESULT_OK && consent != null) LedService.followScreen(this, consent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            LedService.sync(this)
            handle(intent)
        }
        setContent {
            LedApp(store, tab, { tab = it }, ::selectEffect, ::applyLook, ::setActive, ::setShuffle, ::play)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent) {
        if (intent.action == ACTION_FOLLOW_SCREEN) followScreen()
    }

    private fun selectEffect(effect: Effect) {
        if (effect == Effect.SCREEN) return followScreen()
        store.setShuffle(0)
        store.update { it.copy(effect = effect) }
        // Choisir un effet, c'est vouloir le voir : on allume si besoin.
        if (!store.config.value.active) LedService.setActive(this, true)
    }

    private fun play(creation: Creation) {
        store.update { it.copy(custom = creation) }
        selectEffect(Effect.CUSTOM)
    }

    /** Une image arrêtée de l'éditeur ne doit pas rester figée sur les anneaux pendant un jeu. */
    override fun onStop() {
        super.onStop()
        store.preview.value = null
    }

    /** À la mise en route, un premier tirage montre tout de suite le résultat. */
    private fun setShuffle(seconds: Int) {
        val starting = seconds > 0 && store.shuffle.value == 0
        store.setShuffle(seconds)
        if (starting) {
            store.shuffleNow()
            if (!store.config.value.active) LedService.setActive(this, true)
        }
    }

    private fun applyLook(look: LedConfig) {
        store.setShuffle(0)
        store.forgetBefore()
        store.update { look.copy(active = it.active, effect = if (look.effect == Effect.SCREEN) it.effect else look.effect) }
        selectEffect(look.effect)
    }

    /** L1 et R1 changent d'onglet. */
    override fun onKeyDown(keyCode: Int, event: KeyEvent): Boolean {
        val step = when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_L1 -> -1
            KeyEvent.KEYCODE_BUTTON_R1 -> 1
            else -> return super.onKeyDown(keyCode, event)
        }
        if (event.repeatCount == 0) tab = Tab.entries[(tab.ordinal + step).mod(Tab.entries.size)]
        return true
    }

    private fun setActive(active: Boolean) {
        if (active && store.config.value.effect == Effect.SCREEN) followScreen()
        else LedService.setActive(this, active)
    }

    /** L'effet n'est choisi qu'une fois l'accord donné ; un refus ne change donc rien. */
    private fun followScreen() {
        if (store.screen.value != null) return
        val manager = getSystemService(MediaProjectionManager::class.java)
        askCapture.launch(
            if (Build.VERSION.SDK_INT >= 34) {
                manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
            } else {
                manager.createScreenCaptureIntent()
            }
        )
    }

    companion object {
        const val ACTION_FOLLOW_SCREEN = "io.github.thorleds.FOLLOW_SCREEN"
    }
}
