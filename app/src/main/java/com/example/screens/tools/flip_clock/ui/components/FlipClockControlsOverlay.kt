package com.example.screens.tools.flip_clock.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.screens.tools.flip_clock.ui.FlipClockPalette

/**
 * Tap-to-reveal minimalist overlay controls:
 * - Top-left: Back button
 * - Top-right: Settings gear button
 */
@Composable
fun FlipClockControlsOverlay(
    visible: Boolean,
    palette: FlipClockPalette,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = tween(durationMillis = 180)),
        exit = fadeOut(animationSpec = tween(durationMillis = 260)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OverlayControlButton(
                icon = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.fc_back_cd),
                palette = palette,
                onClick = onBackClick,
                modifier = Modifier.testTag("flip_clock_back_button")
            )

            OverlayControlButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.fc_settings_cd),
                palette = palette,
                onClick = onSettingsClick,
                modifier = Modifier.testTag("flip_clock_settings_button")
            )
        }
    }
}

@Composable
private fun OverlayControlButton(
    icon: ImageVector,
    contentDescription: String,
    palette: FlipClockPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.size(48.dp),
        shape = CircleShape,
        color = palette.controlSurface,
        border = BorderStroke(1.dp, palette.controlBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = palette.controlIcon,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
