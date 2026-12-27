package com.example.screens.tools.tasbih

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.components.MydailyDashboardCard
import com.example.components.SectionHeader
import com.example.screens.tools.tasbih.components.TasbihCustomTargetDialog
import com.example.screens.tools.tasbih.components.TasbihDeleteDialog
import com.example.screens.tools.tasbih.components.TasbihFormSheet
import com.example.screens.tools.tasbih.components.TasbihItemCard
import com.example.screens.tools.tasbih.components.TasbihTodayOverviewCard
import com.example.screens.tools.tasbih.data.TasbihEntity
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing

@Composable
fun TasbihDashboardScreen(
    uiState: TasbihDashboardUiState,
    onSearchQueryChange: (String) -> Unit,
    onRefreshDay: () -> Unit,
    onRetryLoad: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onStartWithTarget: (tasbihId: String, target: Int) -> Unit,
    onContinueSession: (tasbihId: String?, sessionId: String) -> Unit,
    onCreateTasbih: (
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onUpdateTasbih: (
        existing: TasbihEntity,
        name: String,
        arabicText: String?,
        pronunciation: String?,
        translation: String?,
        description: String?,
        onSuccess: () -> Unit
    ) -> Unit,
    onResetPresetToDefault: (String, () -> Unit) -> Unit,
    onDeleteCustomTasbih: (String, () -> Unit) -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onConsumeError: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current

    var isFormOpen by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<TasbihEntity?>(null) }
    var deletingItem by remember { mutableStateOf<TasbihEntity?>(null) }
    var customTargetItem by remember { mutableStateOf<TasbihItemUiModel?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshDay()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(uiState.feedbackErrorRes) {
        val resId = uiState.feedbackErrorRes ?: return@LaunchedEffect
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(context.getString(resId))
        onConsumeError()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingItem = null
                    isFormOpen = true
                },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.tasbih_add_fab_label),
                        style = MaterialTheme.typography.labelLarge
                    )
                },
                shape = CircleShape,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("tasbih_add_fab")
            )
        }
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

            LazyColumn(
                modifier = Modifier
                    .widthIn(max = MydailyDimensions.maxContentWidth)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = horizontalMargin,
                    end = horizontalMargin,
                    top = MydailySpacing.md,
                    bottom = 96.dp
                ),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                item(key = "header") {
                    TasbihTopBar(
                        onBackClick = onBackClick,
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings
                    )
                }

                when {
                    uiState.isLoading -> {
                        item(key = "loading_state") {
                            MydailyDashboardCard(modifier = Modifier.testTag("tasbih_loading_state")) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = MydailySpacing.xl),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                                ) {
                                    CircularProgressIndicator()
                                    Text(
                                        text = stringResource(R.string.tasbih_loading_label),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    uiState.loadErrorRes != null -> {
                        item(key = "error_state") {
                            MydailyDashboardCard(modifier = Modifier.testTag("tasbih_error_state")) {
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
                                        text = stringResource(R.string.tasbih_error_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(uiState.loadErrorRes),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                    Button(
                                        onClick = onRetryLoad,
                                        shape = CircleShape,
                                        modifier = Modifier.testTag("tasbih_retry_button")
                                    ) {
                                        Text(stringResource(R.string.tasbih_retry_button))
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        item(key = "overview") {
                            TasbihTodayOverviewCard(
                                todayTotalCounts = uiState.todayTotalCounts,
                                todayCompletedSessions = uiState.todayCompletedSessions,
                                todaySessionCount = uiState.todaySessionCount,
                                activeSessionsCount = uiState.activeSessionsCount,
                                recentDailySummaries = uiState.recentDailySummaries
                            )
                        }

                        item(key = "search") {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChange,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.tasbih_search_placeholder),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.Search,
                                        contentDescription = null
                                    )
                                },
                                trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = { onSearchQueryChange("") },
                                            modifier = Modifier.testTag("tasbih_clear_search_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = stringResource(R.string.tasbih_search_clear_cd)
                                            )
                                        }
                                    }
                                } else null,
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tasbih_search_input")
                            )
                        }

                        if (uiState.favoriteItems.isNotEmpty() && uiState.searchQuery.isBlank()) {
                            item(key = "favorites_header") {
                                SectionHeader(
                                    title = stringResource(R.string.tasbih_section_favorites),
                                    modifier = Modifier.padding(top = MydailySpacing.xs)
                                )
                            }
                            items(
                                items = uiState.favoriteItems,
                                key = { "fav_${it.entity.id}" }
                            ) { item ->
                                TasbihItemCard(
                                    item = item,
                                    onToggleFavorite = { onToggleFavorite(item.entity.id) },
                                    onEditClick = {
                                        editingItem = item.entity
                                        isFormOpen = true
                                    },
                                    onStartWithTarget = { target ->
                                        onStartWithTarget(item.entity.id, target)
                                    },
                                    onCustomTargetClick = {
                                        customTargetItem = item
                                    },
                                    onContinueClick = {
                                        item.activeSession?.let { active ->
                                            onContinueSession(item.entity.id, active.id)
                                        }
                                    },
                                    testTagPrefix = "tasbih_fav_item"
                                )
                            }
                        }

                        item(key = "all_header") {
                            SectionHeader(
                                title = stringResource(R.string.tasbih_section_all),
                                modifier = Modifier.padding(top = MydailySpacing.xs)
                            )
                        }

                        if (uiState.filteredItems.isEmpty()) {
                            item(key = "empty_state") {
                                val isSearching = uiState.searchQuery.isNotBlank()
                                MydailyDashboardCard(modifier = Modifier.testTag("tasbih_empty_state")) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = MydailySpacing.lg),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Adjust,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(36.dp)
                                        )
                                        Spacer(modifier = Modifier.height(MydailySpacing.md))
                                        Text(
                                            text = stringResource(
                                                if (isSearching) R.string.tasbih_empty_search_title else R.string.tasbih_empty_list_title
                                            ),
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                        Text(
                                            text = stringResource(
                                                if (isSearching) R.string.tasbih_empty_search_body else R.string.tasbih_empty_list_body
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        } else {
                            items(
                                items = uiState.filteredItems,
                                key = { "all_${it.entity.id}" }
                            ) { item ->
                                TasbihItemCard(
                                    item = item,
                                    onToggleFavorite = { onToggleFavorite(item.entity.id) },
                                    onEditClick = {
                                        editingItem = item.entity
                                        isFormOpen = true
                                    },
                                    onStartWithTarget = { target ->
                                        onStartWithTarget(item.entity.id, target)
                                    },
                                    onCustomTargetClick = {
                                        customTargetItem = item
                                    },
                                    onContinueClick = {
                                        item.activeSession?.let { active ->
                                            onContinueSession(item.entity.id, active.id)
                                        }
                                    },
                                    testTagPrefix = "tasbih_item"
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (isFormOpen) {
        val currentEditing = editingItem
        TasbihFormSheet(
            editingItem = currentEditing,
            onDismiss = {
                isFormOpen = false
                editingItem = null
            },
            onSave = { name, arabic, pronunciation, translation, description ->
                if (currentEditing == null) {
                    onCreateTasbih(name, arabic, pronunciation, translation, description) {
                        isFormOpen = false
                        editingItem = null
                    }
                } else {
                    onUpdateTasbih(currentEditing, name, arabic, pronunciation, translation, description) {
                        isFormOpen = false
                        editingItem = null
                    }
                }
            },
            onResetPresetToDefault = { preset ->
                onResetPresetToDefault(preset.id) {
                    isFormOpen = false
                    editingItem = null
                }
            },
            onRequestDeleteCustom = { customItem ->
                deletingItem = customItem
            }
        )
    }

    deletingItem?.let { target ->
        TasbihDeleteDialog(
            target = target,
            onConfirmDelete = {
                onDeleteCustomTasbih(target.id) {
                    deletingItem = null
                    isFormOpen = false
                    editingItem = null
                }
            },
            onDismiss = { deletingItem = null }
        )
    }

    customTargetItem?.let { targetItem ->
        TasbihCustomTargetDialog(
            tasbihName = targetItem.entity.name,
            initialTarget = targetItem.entity.targetCount,
            onConfirm = { chosenTarget ->
                customTargetItem = null
                onStartWithTarget(targetItem.entity.id, chosenTarget)
            },
            onDismiss = { customTargetItem = null }
        )
    }
}

@Composable
private fun TasbihTopBar(
    onBackClick: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("tasbih_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.tasbih_back_cd),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        Spacer(modifier = Modifier.width(MydailySpacing.xs))

        Text(
            text = stringResource(R.string.tasbih_dashboard_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        IconButton(
            onClick = onOpenHistory,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("tasbih_history_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.History,
                contentDescription = stringResource(R.string.tasbih_history_cd),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }

        IconButton(
            onClick = onOpenSettings,
            modifier = Modifier
                .size(MydailyDimensions.minTouchTarget)
                .testTag("tasbih_settings_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.tasbih_settings_cd),
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
    }
}
