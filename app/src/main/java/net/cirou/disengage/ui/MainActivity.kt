package net.cirou.disengage.ui

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import net.cirou.disengage.block.BlockService
import net.cirou.disengage.data.Store
import net.cirou.disengage.wall.WallActivity
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    private val store by lazy { Store.get(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DisengageTheme {
                val state by store.state.collectAsStateWithLifecycle()
                var sessionLeft by remember { mutableLongStateOf(store.sessionLeftMs()) }
                var pauseLeft by remember { mutableLongStateOf(store.pauseLeftMs()) }
                var serviceOn by remember { mutableStateOf(BlockService.isEnabled(this)) }
                var editing by rememberSaveable { mutableStateOf(false) }
                var asking by rememberSaveable { mutableStateOf(false) }
                var readingPrivacy by rememberSaveable { mutableStateOf(false) }

                val lifecycle = LocalLifecycleOwner.current.lifecycle
                LaunchedEffect(lifecycle) {
                    lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        while (true) {
                            store.refresh()
                            sessionLeft = store.sessionLeftMs()
                            pauseLeft = store.pauseLeftMs()
                            serviceOn = BlockService.isEnabled(this@MainActivity)
                            delay(500)
                        }
                    }
                }

                // Servizio attivo ma consenso mai dato: va chiesto subito.
                LaunchedEffect(serviceOn, state.consent) {
                    if (serviceOn && !state.consent) asking = true
                }

                Surface(Modifier.fillMaxSize()) {
                    when {
                        readingPrivacy -> PrivacyScreen(onClose = { readingPrivacy = false })

                        !state.setupDone -> RulesScreen(
                            state = state,
                            onSave = {
                                store.changeRules(it)
                                store.finishSetup()
                                asking = true
                            },
                            onCancel = null,
                        )

                        asking -> ConsentScreen(
                            onAccept = {
                                store.setConsent(true)
                                asking = false
                                if (!serviceOn) openAccessibilitySettings()
                            },
                            onDecline = {
                                store.setConsent(false)
                                BlockService.turnOff()
                                asking = false
                            },
                            onPrivacy = { readingPrivacy = true },
                        )

                        editing -> {
                            BackHandler { editing = false }
                            RulesScreen(
                                state = state,
                                onSave = {
                                    store.changeRules(it)
                                    editing = false
                                },
                                onCancel = { editing = false },
                            )
                        }

                        else -> HomeScreen(
                            state = state,
                            sessionLeftMs = sessionLeft,
                            pauseLeftMs = pauseLeft,
                            serviceOn = serviceOn,
                            onEnableService = { asking = true },
                            onOpenApp = ::openApp,
                            onEndSession = {
                                store.endSession()
                                sessionLeft = 0
                            },
                            onEdit = { editing = true },
                            onPrivacy = { readingPrivacy = true },
                        )
                    }
                }
            }
        }
    }

    private fun openAccessibilitySettings() = startActivity(
        // In un task separato, così l'icona di Disengage riporta sempre qui.
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )

    private fun openApp(pkg: String) {
        if (store.refresh().session == null) {
            WallActivity.show(this, pkg)
        } else {
            packageManager.getLaunchIntentForPackage(pkg)?.let(::startActivity)
        }
    }
}
