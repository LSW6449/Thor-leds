package io.github.thorleds

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.database.ContentObserver
import android.media.projection.MediaProjectionManager
import android.os.BatteryManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.provider.Settings
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.android.asCoroutineDispatcher
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * Garde nos couleurs sur les anneaux et joue les animations.
 *
 * Odin Settings réapplique son propre état peu après l'allumage de l'écran et à chaque
 * changement de ses clés : on réécrit donc le nôtre juste après.
 */
class LedService : Service() {

    private lateinit var store: LedStore
    private lateinit var driver: LedDriver
    private lateinit var handler: Handler
    private lateinit var scope: CoroutineScope

    @Volatile private var lastStartId = 0

    // Uniquement lus et modifiés sur [ledThread].
    private var screenOn = true
    private var battery = 100
    private var capture: ScreenCapture? = null
    private var tracker = InputTracker()
    private var smoother = Smoother()

    private var shown = Frame(0, 0)
    private var fadeFrom = shown
    private var fadeStart = -FADE_MS

    private val tick = Runnable { render() }
    private val shuffle = Runnable { store.shuffleNow() }
    private val reapply = Runnable {
        store.supported.value = driver.enable()
        // Le programme natif a pu être arrêté pendant la veille.
        if (store.ringProblem.value == "" && !driver.rings.connected) connectRings()
        render()
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> {
                    screenOn = false
                    driver.rings.pause()
                    handler.removeCallbacks(shuffle)
                    return
                }
                Intent.ACTION_SCREEN_ON -> {
                    screenOn = true
                    scheduleShuffle()
                    scheduleReapply(SCREEN_ON_DELAY_MS)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 100)
                    val max = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
                    battery = level * 100 / max
                }
            }
            render()
        }
    }

    override fun onCreate() {
        super.onCreate()
        store = LedStore.get(this)
        goForeground(capturing = false)
        driver = LedDriver(this)
        handler = Handler(ledThread.looper)
        scope = CoroutineScope(handler.asCoroutineDispatcher())
        screenOn = getSystemService(PowerManager::class.java).isInteractive

        registerReceiver(receiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }, null, handler)
        LedDriver.SYSTEM_KEYS.forEach {
            contentResolver.registerContentObserver(Settings.System.getUriFor(it), false, observer)
        }

        handler.post(reapply)
        scope.launch {
            store.config.collect {
                // Avec l'identifiant, une relance déjà en route n'est pas perdue.
                if (it.effect != Effect.SCREEN) stopCapture()
                if (it.active) render() else stopSelf(lastStartId)
            }
        }
        scope.launch { store.preview.collect { render() } }
        scope.launch { store.shuffle.collect { scheduleShuffle() } }
        scope.launch {
            store.shuffleCount.drop(1).collect {
                // Tirage demandé par la minuterie ou par l'écran : fondu, et la minuterie repart.
                fadeFrom = shown
                fadeStart = SystemClock.elapsedRealtime()
                scheduleShuffle()
            }
        }
        scope.launch { store.ringRetry.collect { connectRings() } }
    }

    private val observer by lazy {
        object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean) = scheduleReapply(SETTINGS_DELAY_MS)
        }
    }

    private fun scheduleReapply(delayMs: Long) {
        handler.removeCallbacks(reapply)
        handler.postDelayed(reapply, delayMs)
    }

    private fun scheduleShuffle() {
        handler.removeCallbacks(shuffle)
        val seconds = store.shuffle.value
        if (seconds > 0 && screenOn) handler.postDelayed(shuffle, seconds * 1000L)
    }

    private fun render() {
        handler.removeCallbacks(tick)
        val config = store.config.value
        if (!config.active || !store.supported.value || !screenOn) return
        val now = SystemClock.elapsedRealtime()
        val screen = capture?.colors?.let { smoother.step(it, 0.08f + 0.6f * config.speed) }
        store.screen.value = screen
        val target = store.preview.value?.map { Effects.scale(it, config.brightness) }
            ?: Effects.frame(config, now, battery, screen, store.input.value ?: Input())
        val fade = (now - fadeStart).toFloat() / FADE_MS
        shown = if (fade >= 1) target else Frame(target.leds.mapIndexed { i, c -> Effects.blend(fadeFrom.leds[i], c, fade.coerceAtLeast(0f)) })
        driver.show(shown)
        followPad(config.effect.kind == Kind.REACTIVE)
        if (fade < 1 || config.effect.animated && (config.effect != Effect.SCREEN || capture != null)) {
            handler.postDelayed(tick, when {
                driver.usesService && !driver.rings.connected -> SLOW_FRAME_MS
                config.effect.kind == Kind.REACTIVE -> REACTIVE_FRAME_MS
                else -> FRAME_MS
            })
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Relance après un arrêt demandé entre-temps par la tuile ou l'écran.
        lastStartId = startId
        if (!store.config.value.active) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        val consent = intent?.getParcelableExtra(EXTRA_CONSENT, Intent::class.java)
        if (consent != null) {
            // Android exige le type mediaProjection avant la création de la projection.
            goForeground(capturing = true)
            handler.post { startCapture(consent) }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        unregisterReceiver(receiver)
        contentResolver.unregisterContentObserver(observer)
        scope.cancel()
        handler.removeCallbacksAndMessages(null)
        handler.post {
            stopCapture(stillRunning = false)
            store.input.value = null
            driver.restoreSystem()
        }
        super.onDestroy()
    }

    /** La manette n'est lue que pendant les effets qui en ont besoin. */
    private fun followPad(on: Boolean) {
        if (!on || !driver.rings.connected) store.input.value = null
        driver.rings.follow(on) { state ->
            handler.post {
                if (store.config.value.effect.kind == Kind.REACTIVE && driver.rings.connected) {
                    store.input.value = tracker.update(state, SystemClock.elapsedRealtime())
                }
            }
        }
    }

    private fun connectRings() {
        handler.removeCallbacks(connect)
        driver.rings.close()
        store.ringProblem.value = null
        if (driver.rings.launch()) {
            triesLeft = CONNECT_TRIES
            handler.postDelayed(connect, CONNECT_MS)
        } else {
            store.ringProblem.value = getString(R.string.error_no_service)
        }
    }

    private var triesLeft = 0
    private val connect: Runnable = object : Runnable {
        override fun run() {
            if (driver.rings.connect()) {
                store.ringProblem.value = ""
                driver.enable()
                render()
            } else if (--triesLeft > 0) {
                handler.postDelayed(this, CONNECT_MS)
            } else {
                store.ringProblem.value = driver.rings.lastLog() ?: getString(R.string.error_no_answer)
            }
        }
    }

    private fun startCapture(consent: Intent) {
        stopCapture(stillRunning = false)
        try {
            val projection = getSystemService(MediaProjectionManager::class.java)
                .getMediaProjection(Activity.RESULT_OK, consent) ?: error("projection refusée")
            smoother = Smoother()
            capture = ScreenCapture(projection, handler, onStopped = {
                capture = null
                captureEnded()
            }).also { it.start() }
        } catch (e: Exception) {
            Log.w("ThorLeds", "Capture d'écran impossible", e)
            capture?.stop()
            capture = null
            captureEnded()
        }
        render()
    }

    private fun stopCapture(stillRunning: Boolean = true) {
        val running = capture ?: return
        capture = null
        running.stop()
        store.screen.value = null
        if (stillRunning) captureEnded()
    }

    /** Capture finie, parfois coupée par le système : retour aux couleurs fixes. */
    private fun captureEnded() {
        store.screen.value = null
        goForeground(capturing = false)
        render()
    }

    private fun goForeground(capturing: Boolean) {
        var type = if (capturing) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION else 0
        if (Build.VERSION.SDK_INT >= 34) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        startForeground(1, notification(capturing), type)
    }

    /** Langue changée : la notification déjà affichée est traduite. */
    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        getSystemService(NotificationManager::class.java).notify(1, notification(capture != null))
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun notification(capturing: Boolean): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_ring)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(
                when {
                    capturing -> getString(R.string.notification_screen)
                    store.config.value.effect == Effect.SCREEN -> getString(R.string.notification_resume)
                    else -> null
                }
            )
            .setContentIntent(open)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL = "leds"

        /** Commun à toutes les instances : une restauration finit toujours avant la relance suivante. */
        private val ledThread by lazy { HandlerThread("leds").apply { start() } }

        private const val SCREEN_ON_DELAY_MS = 900L
        private const val SETTINGS_DELAY_MS = 300L
        private const val FRAME_MS = 40L
        private const val FADE_MS = 700L
        private const val REACTIVE_FRAME_MS = 25L
        private const val EXTRA_CONSENT = "consent"
        private const val CONNECT_TRIES = 25
        private const val CONNECT_MS = 150L
        /** PServerBinder lance un shell par commande : on ralentit pour ne pas gêner les jeux. */
        private const val SLOW_FRAME_MS = 150L

        fun setActive(context: Context, active: Boolean) {
            LedStore.get(context).update { it.copy(active = active) }
            sync(context)
        }

        /** [consent] : résultat de la demande de capture d'écran d'Android. */
        fun followScreen(context: Context, consent: Intent) {
            LedStore.get(context).apply {
                setShuffle(0)
                update { it.copy(active = true, effect = Effect.SCREEN) }
            }
            context.startForegroundService(
                Intent(context, LedService::class.java).putExtra(EXTRA_CONSENT, consent)
            )
        }

        fun sync(context: Context) {
            val store = LedStore.get(context)
            // L'arrêt, lui, est fait par le service quand il voit active passer à false.
            if (store.config.value.active) {
                context.startForegroundService(Intent(context, LedService::class.java))
            }
        }
    }
}
