package com.example.screens.tools.flip_clock.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.roundToInt

@Immutable
data class BatteryStatus(
    val percentage: Int = 100,
    val isCharging: Boolean = false,
    val isAvailable: Boolean = false
)

object BatteryStatusParser {
    fun computePercentage(level: Int, scale: Int, fallbackCapacity: Int? = null): Int? {
        if (level >= 0 && scale > 0) {
            return ((level * 100f) / scale.toFloat()).roundToInt().coerceIn(0, 100)
        }
        return fallbackCapacity?.takeIf { it in 0..100 }
    }

    fun isChargingFromExtras(status: Int, plugged: Int): Boolean {
        val chargingStatus = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0)
        return chargingStatus || plugged != 0
    }

    fun fromIntent(intent: Intent?, batteryManager: BatteryManager?): BatteryStatus {
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val fallback = batteryManager
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
        val percentage = computePercentage(level, scale, fallback)
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val charging = if (intent != null) {
            isChargingFromExtras(status, plugged)
        } else {
            batteryManager?.isCharging == true
        }
        return if (percentage != null) {
            BatteryStatus(
                percentage = percentage,
                isCharging = charging,
                isAvailable = true
            )
        } else {
            BatteryStatus(
                percentage = 100,
                isCharging = charging,
                isAvailable = false
            )
        }
    }
}

/**
 * Registers a lifecycle-aware BroadcastReceiver for [Intent.ACTION_BATTERY_CHANGED]
 * and pushes dynamic battery percentage and charging updates to [onBatteryStatusChanged].
 * Automatically unregisters on ON_STOP and when leaving composition.
 */
@Composable
fun ObserveBatteryStatusEffect(
    onBatteryStatusChanged: (BatteryStatus) -> Unit
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(appContext, lifecycleOwner) {
        val batteryManager = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val filter = IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        var isRegistered = false

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                onBatteryStatusChanged(BatteryStatusParser.fromIntent(intent, batteryManager))
            }
        }

        fun register() {
            if (isRegistered) return
            val stickyIntent = ContextCompat.registerReceiver(
                appContext,
                receiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isRegistered = true
            onBatteryStatusChanged(BatteryStatusParser.fromIntent(stickyIntent, batteryManager))
        }

        fun unregister() {
            if (!isRegistered) return
            try {
                appContext.unregisterReceiver(receiver)
            } catch (_: IllegalArgumentException) {
                // Already unregistered safely
            } finally {
                isRegistered = false
            }
        }

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            unregister()
        }
    }
}
