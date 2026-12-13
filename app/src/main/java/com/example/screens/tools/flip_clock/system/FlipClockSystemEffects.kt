package com.example.screens.tools.flip_clock.system

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

/**
 * Unwraps ContextWrappers (such as LocalizedContextThemeWrapper) to safely locate the host Activity.
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext?.findActivity()
    else -> null
}

/**
 * Holds captured window and orientation state so exiting the Flip Clock cleanly restores
 * the exact pre-entry Activity state (even if called from both Back button and onDispose).
 */
class FlipClockSystemStateController(
    private val activity: Activity?,
    private val view: android.view.View
) {
    private var hasEntered = false
    private var hasRestored = false
    private var previousOrientation: Int = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    private var previousSystemBarsBehavior: Int = WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
    private var hadKeepScreenOn: Boolean = false

    fun enterFlipClockMode() {
        val host = activity ?: return
        if (!hasEntered) {
            hasEntered = true
            previousOrientation = host.requestedOrientation
            hadKeepScreenOn =
                (host.window.attributes.flags and WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) != 0
            val controller = WindowCompat.getInsetsController(host.window, view)
            previousSystemBarsBehavior = controller.systemBarsBehavior
        }
        hasRestored = false

        // 1. Force sensor landscape while active
        if (host.requestedOrientation != ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE) {
            host.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }

        // 2. Keep display awake without modifying global device screen timeout
        host.window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // 3. Enable immersive full-screen while preserving transient edge-swipe gestures
        applyImmersiveBars()
    }

    fun applyImmersiveBars() {
        val host = activity ?: return
        if (hasRestored) return
        val controller = WindowCompat.getInsetsController(host.window, view)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    fun restorePreviousSystemState(isDarkThemeOnExit: Boolean) {
        val host = activity ?: return
        if (!hasEntered || hasRestored) return
        if (host.isChangingConfigurations) return

        hasRestored = true

        // 1. Remove FLAG_KEEP_SCREEN_ON if we added it
        if (!hadKeepScreenOn) {
            host.window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }

        // 2. Restore system bars and appearance for the rest of the app
        val controller = WindowCompat.getInsetsController(host.window, view)
        controller.systemBarsBehavior = previousSystemBarsBehavior
        controller.show(WindowInsetsCompat.Type.systemBars())
        controller.isAppearanceLightStatusBars = !isDarkThemeOnExit
        controller.isAppearanceLightNavigationBars = !isDarkThemeOnExit

        // 3. Restore original Activity orientation policy
        host.requestedOrientation = previousOrientation
    }
}

/**
 * Coordinates Landscape orientation lock, Immersive Full-Screen mode, and Keep-Screen-Awake
 * for the Flip Clock lifecycle, returning a controller so Back/Exit invokes immediate cleanup.
 */
@Composable
fun rememberFlipClockSystemController(
    isDarkTheme: Boolean
): FlipClockSystemStateController {
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val activity = remember(context) { context.findActivity() }
    val latestIsDarkTheme by rememberUpdatedState(isDarkTheme)

    val controller = remember(activity, view) {
        FlipClockSystemStateController(
            activity = activity,
            view = view
        )
    }

    LaunchedEffect(controller, isDarkTheme) {
        controller.applyImmersiveBars()
    }

    DisposableEffect(controller, lifecycleOwner) {
        controller.enterFlipClockMode()

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                controller.applyImmersiveBars()
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            controller.restorePreviousSystemState(isDarkThemeOnExit = latestIsDarkTheme)
        }
    }

    return controller
}
