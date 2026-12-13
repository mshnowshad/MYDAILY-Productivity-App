package com.example.screens.tools.flip_clock.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Observes system time, timezone, and date change broadcasts as well as ON_RESUME
 * so the Flip Clock immediately resynchronizes with the device clock.
 */
@Composable
fun ObserveSystemTimeChangesEffect(
    onTimeOrZoneChanged: () -> Unit,
    onActiveStateChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(appContext, lifecycleOwner) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        var isRegistered = false

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                onTimeOrZoneChanged()
            }
        }

        fun register() {
            if (isRegistered) return
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isRegistered = true
        }

        fun unregister() {
            if (!isRegistered) return
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered
            } finally {
                isRegistered = false
            }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    register()
                    onActiveStateChanged(true)
                    onTimeOrZoneChanged()
                }
                Lifecycle.Event.ON_RESUME -> {
                    onActiveStateChanged(true)
                    onTimeOrZoneChanged()
                }
                Lifecycle.Event.ON_STOP -> {
                    onActiveStateChanged(false)
                    unregister()
                }
                else -> Unit
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
            onActiveStateChanged(true)
            onTimeOrZoneChanged()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            onActiveStateChanged(false)
            unregister()
        }
    }
}
