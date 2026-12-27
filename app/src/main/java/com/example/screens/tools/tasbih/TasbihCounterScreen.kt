package com.example.screens.tools.tasbih

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.components.MydailyDashboardCard
import com.example.screens.tools.tasbih.components.TasbihCompletionDialog
import com.example.screens.tools.tasbih.components.TasbihFinishEarlyDialog
import com.example.screens.tools.tasbih.components.TasbihResetDialog
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TasbihCounterScreen(
    uiState: TasbihCounterUiState,
    soundEnabled: Boolean = true,
    hapticEnabled: Boolean = true,
    onToggleSound: (Boolean) -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {},
    onIncrement: () -> Unit,
    onUndo: () -> Unit,
    onRequestReset: () -> Unit,
    onDismissResetDialog: () -> Unit,
    onConfirmReset: () -> Unit,
    onRequestFinish: () -> Unit,
    onDismissFinishEarlyDialog: () -> Unit,
    onConfirmFinish: () -> Unit,
    onDismissCompletionDialog: () -> Unit,
    onOpenSettings: () -> Unit,
    onViewSessionDetails: (sessionId: String) -> Unit,
    onReturnToDashboard: () -> Unit,
    onBackClick: () -> Unit,
    onConsumeError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val view = LocalView.current
    val snackbarHostState = remember { SnackbarHostState() }
    val semantic = MydailyTheme.semanticColors

    // Keep the screen awake while Counter is open; restore previous flag on exit.
    DisposableEffect(view) {
        val previous = view.keepScreenOn
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = previous
        }
    }

    LaunchedEffect(uiState.errorRes) {
        val resId = uiState.errorRes ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(context.getString(resId))
        onConsumeError()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasbih_counter_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            val horizontalMargin = if (maxWidth >= MydailyDimensions.widePhoneThreshold) {
                MydailySpacing.xl
            } else {
                MydailySpacing.lg
            }
            val circleSize = remember(maxWidth, maxHeight) {
                val maxByWidth = (maxWidth - horizontalMargin * 2 - 24.dp).coerceAtMost(276.dp)
                val maxByHeight = (maxHeight * 0.38f).coerceAtLeast(196.dp)
                minOf(maxByWidth, maxByHeight).coerceIn(196.dp, 276.dp)
            }

            Column(
                modifier = Modifier
                    .widthIn(max = MydailyDimensions.maxContentWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalMargin, vertical = MydailySpacing.md),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                TasbihCounterTopBar(
                    canReset = uiState.canReset,
                    status = uiState.status,
                    showStatusBadge = uiState.isReadOnly,
                    soundEnabled = soundEnabled,
                    hapticEnabled = hapticEnabled,
                    onToggleSound = onToggleSound,
                    onToggleHaptic = onToggleHaptic,
                    onBackClick = onBackClick,
                    onResetClick = onRequestReset,
                    onSettingsClick = onOpenSettings
                )

                when {
                    uiState.isLoading -> {
                        MydailyDashboardCard(modifier = Modifier.testTag("tasbih_counter_loading")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = MydailySpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.tasbih_counter_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    uiState.session == null -> {
                        MydailyDashboardCard(modifier = Modifier.testTag("tasbih_counter_not_found")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = MydailySpacing.lg),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = stringResource(R.string.tasbih_counter_not_found),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                Button(
                                    onClick = onBackClick,
                                    shape = CircleShape
                                ) {
                                    Text(stringResource(R.string.tasbih_back_cd))
                                }
                            }
                        }
                    }

                    else -> {
                        val session = uiState.session

                        if (uiState.isReadOnly) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.surfaceContainer,
                                border = BorderStroke(1.dp, semantic.hairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tasbih_counter_read_only_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(MydailySpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_counter_read_only_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        TasbihInfoCard(
                            name = session.tasbihNameSnapshot,
                            arabicText = session.arabicTextSnapshot,
                            pronunciation = uiState.pronunciation,
                            translation = uiState.translation
                        )

                        TargetProgressRow(
                            currentCount = uiState.currentCount,
                            selectedTarget = uiState.selectedTarget,
                            progressFraction = uiState.progressFraction,
                            saveState = uiState.saveState,
                            isCompleted = uiState.status == TasbihSessionStatus.COMPLETED
                        )

                        Spacer(modifier = Modifier.weight(1f, fill = true))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = MydailySpacing.sm),
                            contentAlignment = Alignment.Center
                        ) {
                            MainCounterCircle(
                                count = uiState.currentCount,
                                target = uiState.selectedTarget,
                                size = circleSize,
                                status = uiState.status,
                                enabled = uiState.canIncrement,
                                onClick = onIncrement
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f, fill = true))

                        if (uiState.isReadOnly) {
                            OutlinedButton(
                                onClick = { onViewSessionDetails(session.id) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = MydailyDimensions.minTouchTarget)
                                    .testTag("tasbih_counter_details_button")
                            ) {
                                Text(stringResource(R.string.tasbih_counter_action_details))
                            }
                        } else {
                            CounterBottomControls(
                                canUndo = uiState.canUndo,
                                canReset = uiState.canReset && !uiState.isBusy,
                                canFinish = uiState.canFinish && !uiState.isBusy,
                                onUndo = onUndo,
                                onReset = onRequestReset,
                                onFinish = onRequestFinish
                            )
                        }
                    }
                }
            }
        }
    }

    val activeSession = uiState.session
    if (uiState.showResetDialog && activeSession != null) {
        TasbihResetDialog(
            currentCount = activeSession.currentCount,
            selectedTarget = activeSession.selectedTarget,
            onConfirm = onConfirmReset,
            onDismiss = onDismissResetDialog
        )
    }

    if (uiState.showFinishEarlyDialog && activeSession != null) {
        TasbihFinishEarlyDialog(
            currentCount = activeSession.currentCount,
            selectedTarget = activeSession.selectedTarget,
            onConfirm = onConfirmFinish,
            onDismiss = onDismissFinishEarlyDialog
        )
    }

    if (uiState.showCompletionDialog && activeSession != null) {
        TasbihCompletionDialog(
            tasbihName = activeSession.tasbihNameSnapshot,
            completedCount = activeSession.currentCount,
            selectedTarget = activeSession.selectedTarget,
            onReturnToDashboard = {
                onDismissCompletionDialog()
                onReturnToDashboard()
            },
            onViewSessionDetails = {
                onDismissCompletionDialog()
                onViewSessionDetails(activeSession.id)
            },
            onDismiss = onDismissCompletionDialog
        )
    }
}

@Composable
private fun TasbihCounterTopBar(
    canReset: Boolean,
    status: TasbihSessionStatus,
    showStatusBadge: Boolean,
    soundEnabled: Boolean,
    hapticEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onBackClick: () -> Unit,
    onResetClick: () -> Unit,
    onSettingsClick: () -> Unit
) {
    val semantic = MydailyTheme.semanticColors
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("tasbih_counter_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.tasbih_back_cd),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.width(MydailySpacing.xs))

        Text(
            text = stringResource(R.string.tasbih_counter_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        if (showStatusBadge) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (status == TasbihSessionStatus.COMPLETED) {
                    semantic.successContainer
                } else {
                    semantic.surfaceContainer
                }
            ) {
                Text(
                    text = stringResource(
                        if (status == TasbihSessionStatus.COMPLETED) {
                            R.string.tasbih_counter_status_completed
                        } else {
                            R.string.tasbih_counter_status_reset
                        }
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (status == TasbihSessionStatus.COMPLETED) {
                        semantic.success
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.width(MydailySpacing.xs))
        }

        Box {
            IconButton(
                onClick = { menuExpanded = true },
                modifier = Modifier
                    .size(MydailyDimensions.minTouchTarget)
                    .testTag("tasbih_counter_menu_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.tasbih_counter_menu_cd),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tasbih_settings_sound_title)) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (soundEnabled) {
                                Icons.AutoMirrored.Outlined.VolumeUp
                            } else {
                                Icons.AutoMirrored.Outlined.VolumeOff
                            },
                            contentDescription = null,
                            tint = if (soundEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    trailingIcon = {
                        if (soundEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = { onToggleSound(!soundEnabled) },
                    modifier = Modifier.testTag("tasbih_counter_menu_sound")
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tasbih_settings_haptic_title)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Vibration,
                            contentDescription = null,
                            tint = if (hapticEnabled) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    },
                    trailingIcon = {
                        if (hapticEnabled) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    },
                    onClick = { onToggleHaptic(!hapticEnabled) },
                    modifier = Modifier.testTag("tasbih_counter_menu_haptic")
                )
                HorizontalDivider(color = semantic.hairlineBorder)
                if (canReset) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.tasbih_counter_menu_reset)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = null
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onResetClick()
                        },
                        modifier = Modifier.testTag("tasbih_counter_menu_reset")
                    )
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tasbih_counter_menu_settings)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onSettingsClick()
                    },
                    modifier = Modifier.testTag("tasbih_counter_menu_settings")
                )
            }
        }
    }
}

@Composable
private fun TasbihInfoCard(
    name: String,
    arabicText: String?,
    pronunciation: String?,
    translation: String?
) {
    MydailyDashboardCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
        ) {
            if (!arabicText.isNullOrBlank()) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Text(
                        text = arabicText,
                        style = MaterialTheme.typography.headlineLarge.copy(
                            textDirection = TextDirection.Rtl,
                            lineHeight = 40.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = MydailySpacing.xs)
                            .testTag("tasbih_counter_arabic")
                    )
                }
            }
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                modifier = Modifier.testTag("tasbih_counter_name")
            )
            if (!pronunciation.isNullOrBlank()) {
                Text(
                    text = pronunciation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (!translation.isNullOrBlank()) {
                Text(
                    text = translation,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TargetProgressRow(
    currentCount: Int,
    selectedTarget: Int,
    progressFraction: Float,
    saveState: TasbihSaveState,
    isCompleted: Boolean
) {
    val semantic = MydailyTheme.semanticColors
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "tasbih_progress"
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                Text(
                    text = stringResource(
                        R.string.tasbih_counter_progress_format,
                        currentCount,
                        selectedTarget
                    ),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.testTag("tasbih_counter_progress_text")
                )
                Text(
                    text = stringResource(R.string.tasbih_counter_locked_target),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SaveStatusChip(saveState = saveState)
        }

        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .testTag("tasbih_counter_progress_bar"),
            color = if (isCompleted) semantic.success else MaterialTheme.colorScheme.primary,
            trackColor = semantic.surfaceContainer,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun SaveStatusChip(saveState: TasbihSaveState) {
    val semantic = MydailyTheme.semanticColors
    when (saveState) {
        TasbihSaveState.IDLE -> Unit
        TasbihSaveState.SAVING -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("tasbih_save_status_saving")
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = stringResource(R.string.tasbih_counter_saving),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TasbihSaveState.SAVED -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("tasbih_save_status_saved")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    tint = semantic.success,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.tasbih_counter_saved),
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.success
                )
            }
        }
        TasbihSaveState.ERROR -> {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.testTag("tasbih_save_status_error")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = stringResource(R.string.tasbih_counter_save_error),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun MainCounterCircle(
    count: Int,
    target: Int,
    size: Dp,
    status: TasbihSessionStatus,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val semantic = MydailyTheme.semanticColors
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pulseProgress = remember { Animatable(1f) }
    var lastAnimatedCount by remember { mutableStateOf(count) }

    LaunchedEffect(count) {
        if (count > lastAnimatedCount) {
            pulseProgress.snapTo(0f)
            pulseProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        lastAnimatedCount = count
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tasbih_tap_scale"
    )

    val containerColor = when {
        status == TasbihSessionStatus.COMPLETED -> semantic.successContainer
        status == TasbihSessionStatus.RESET -> semantic.surfaceContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val borderColor = when {
        status == TasbihSessionStatus.COMPLETED -> semantic.success
        status == TasbihSessionStatus.RESET -> semantic.hairlineBorder
        else -> MaterialTheme.colorScheme.primary
    }
    val countColor = when {
        status == TasbihSessionStatus.COMPLETED -> semantic.success
        status == TasbihSessionStatus.RESET -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }

    val cdText = if (enabled) {
        stringResource(R.string.tasbih_counter_tap_cd, count, target)
    } else {
        stringResource(R.string.tasbih_counter_read_only_cd, count, target)
    }

    val digitCount = count.toString().length
    val countFontSize = when {
        digitCount >= 6 -> 44.sp
        digitCount == 5 -> 52.sp
        digitCount == 4 -> 60.sp
        else -> 72.sp
    }

    Box(
        modifier = Modifier.size(size + 28.dp),
        contentAlignment = Alignment.Center
    ) {
        // Calm expanding ripple ring on every increment.
        Canvas(modifier = Modifier.fillMaxSize()) {
            val p = pulseProgress.value
            if (p < 1f) {
                val baseRadius = (size.toPx() / 2f)
                val maxExpand = 14.dp.toPx()
                val ringRadius = baseRadius + (maxExpand * p)
                val ringAlpha = (1f - p) * 0.30f
                drawCircle(
                    color = borderColor.copy(alpha = ringAlpha),
                    radius = ringRadius,
                    style = Stroke(width = 3.dp.toPx() * (1f - p * 0.5f))
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = containerColor,
            border = BorderStroke(width = 2.dp, color = borderColor),
            modifier = Modifier
                .size(size)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .semantics { contentDescription = cdText }
                .clickable(
                    enabled = enabled,
                    role = Role.Button,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(bounded = true),
                    onClick = onClick
                )
                .testTag("tasbih_counter_tap_circle")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(MydailySpacing.lg),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = countFontSize,
                        lineHeight = countFontSize,
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = countColor,
                    maxLines = 1,
                    modifier = Modifier.testTag("tasbih_counter_value")
                )
                Spacer(modifier = Modifier.height(MydailySpacing.sm))
                if (status == TasbihSessionStatus.COMPLETED) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = countColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(R.string.tasbih_counter_status_completed),
                            style = MaterialTheme.typography.labelMedium,
                            color = countColor
                        )
                    }
                } else {
                    Text(
                        text = stringResource(
                            if (status == TasbihSessionStatus.ACTIVE) {
                                R.string.tasbih_counter_tap_hint
                            } else {
                                R.string.tasbih_counter_status_reset
                            }
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = countColor.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CounterBottomControls(
    canUndo: Boolean,
    canReset: Boolean,
    canFinish: Boolean,
    onUndo: () -> Unit,
    onReset: () -> Unit,
    onFinish: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = MydailySpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedButton(
            onClick = onUndo,
            enabled = canUndo,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MydailyDimensions.minTouchTarget)
                .testTag("tasbih_counter_undo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.Undo,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.tasbih_counter_action_undo),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        OutlinedButton(
            onClick = onReset,
            enabled = canReset,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MydailyDimensions.minTouchTarget)
                .testTag("tasbih_counter_reset_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.tasbih_counter_action_reset),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Button(
            onClick = onFinish,
            enabled = canFinish,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = MydailyDimensions.minTouchTarget)
                .testTag("tasbih_counter_finish_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Check,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = stringResource(R.string.tasbih_counter_action_finish),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
