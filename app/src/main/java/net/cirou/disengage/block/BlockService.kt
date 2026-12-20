package net.cirou.disengage.block

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.core.content.ContextCompat
import net.cirou.disengage.R
import net.cirou.disengage.core.Engine
import net.cirou.disengage.core.MINUTE_MS
import net.cirou.disengage.data.Store
import net.cirou.disengage.ui.MainActivity
import net.cirou.disengage.wall.WallActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.launch

/** Rileva l'app in primo piano e, se serve, le mette davanti il muro. */
class BlockService : AccessibilityService() {
    private val store by lazy { Store.get(this) }
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var keyboards = emptySet<String>()
    private var foreground: String? = null
    private var started = false

    private val check = Runnable { enforce() }
    private val warn = Runnable {
        if (foreground in store.state.value.rules.blocked) {
            Toast.makeText(this, R.string.one_minute_left, Toast.LENGTH_LONG).show()
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            // Anche i timer si fermano quando il telefono dorme: al risveglio si ricontrolla.
            enforce()
            schedule()
        }
    }

    override fun onServiceConnected() {
        instance = this
        // Attivato dalle impostazioni senza passare dal consenso: si va a chiederlo.
        if (!store.state.value.consent) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        keyboards = getSystemService(InputMethodManager::class.java)
            .enabledInputMethodList.map { it.packageName }.toSet()
        if (started) return
        started = true
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON).apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screenReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        scope.launch {
            store.state.distinctUntilChangedBy { it.session }.collect {
                schedule()
                enforce()
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!store.state.value.consent) return
        val pkg = event.packageName?.toString() ?: return
        // Tastiera, tendina e dialoghi di sistema stanno sopra un'app, non la sostituiscono.
        if (pkg in OVERLAYS || pkg in keyboards) return
        foreground = pkg
        enforce()
    }

    /** Aggiorna il timer in base all'app in uso e, se non c'è una sessione, mostra il muro. */
    private fun enforce() {
        val pkg = foreground ?: return
        val inUse = pkg in store.state.value.rules.blocked && isScreenInUse()
        if (Engine.isBlocked(store.setInUse(inUse), pkg)) WallActivity.show(this, pkg)
    }

    private fun isScreenInUse() = getSystemService(PowerManager::class.java).isInteractive &&
        !getSystemService(KeyguardManager::class.java).isKeyguardLocked

    private fun schedule() {
        handler.removeCallbacks(check)
        handler.removeCallbacks(warn)
        if (store.state.value.session?.running != true) return
        val left = store.sessionLeftMs()
        handler.postDelayed(check, left + 50)
        if (left > MINUTE_MS) handler.postDelayed(warn, left - MINUTE_MS)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        instance = null
        handler.removeCallbacksAndMessages(null)
        scope.cancel()
        // Senza servizio non si sa più quale app è in uso.
        store.setInUse(false)
        if (started) unregisterReceiver(screenReceiver)
        super.onDestroy()
    }

    companion object {
        private val OVERLAYS = setOf("android", "com.android.systemui")

        private var instance: BlockService? = null

        /** Dopo un rifiuto il servizio non deve restare attivo. */
        fun turnOff() {
            instance?.disableSelf()
        }

        fun isEnabled(context: Context): Boolean =
            context.getSystemService(AccessibilityManager::class.java)
                .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
                .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
    }
}
