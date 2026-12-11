package com.example.screens.home.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.home.DashboardWidgetConfig
import com.example.screens.home.DashboardWidgetId
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomizeDashboardSheet(
    widgetConfigs: List<DashboardWidgetConfig>,
    onToggleVisibility: (DashboardWidgetId) -> Unit,
    onMoveUp: (DashboardWidgetId) -> Unit,
    onMoveDown: (DashboardWidgetId) -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("customize_dashboard_sheet")
    ) {
        WithActiveAppLanguage {
            Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = MydailySpacing.xxl)
                .padding(bottom = MydailySpacing.xl)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.customize_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onResetDefault,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("customize_reset_button")
                ) {
                    Text(text = stringResource(R.string.customize_reset))
                }
            }
            Text(
                text = stringResource(R.string.customize_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)) {
                widgetConfigs.forEachIndexed { index, config ->
                    val label = widgetDisplayName(config.id)
                    val icon = widgetDisplayIcon(config.id)
                    CustomizeWidgetRow(
                        label = label,
                        icon = icon,
                        isVisible = config.isVisible,
                        canMoveUp = index > 0,
                        canMoveDown = index < widgetConfigs.lastIndex,
                        widgetTag = config.id.name.lowercase(),
                        onMoveUp = { onMoveUp(config.id) },
                        onMoveDown = { onMoveDown(config.id) },
                        onToggleVisibility = { onToggleVisibility(config.id) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.xl))
            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("customize_done_button"),
                shape = CircleShape
            ) {
                Text(text = stringResource(R.string.customize_done))
            }
        }
        }
    }
}

@Composable
private fun CustomizeWidgetRow(
    label: String,
    icon: ImageVector,
    isVisible: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    widgetTag: String,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleVisibility: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = if (isVisible) {
            MaterialTheme.colorScheme.surface
        } else {
            MydailyTheme.semanticColors.surfaceContainer
        },
        border = BorderStroke(1.dp, MydailyTheme.semanticColors.hairlineBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = MydailySpacing.md, end = MydailySpacing.sm, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isVisible) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
            Spacer(modifier = Modifier.width(MydailySpacing.md))
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall,
                color = if (isVisible) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onMoveUp,
                enabled = canMoveUp,
                modifier = Modifier.testTag("move_up_$widgetTag")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = stringResource(R.string.customize_move_up_cd, label)
                )
            }
            IconButton(
                onClick = onMoveDown,
                enabled = canMoveDown,
                modifier = Modifier.testTag("move_down_$widgetTag")
            ) {
                Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = stringResource(R.string.customize_move_down_cd, label)
                )
            }
            Switch(
                checked = isVisible,
                onCheckedChange = { onToggleVisibility() },
                modifier = Modifier.testTag("toggle_visibility_$widgetTag")
            )
        }
    }
}

@Composable
private fun widgetDisplayName(id: DashboardWidgetId): String = when (id) {
    DashboardWidgetId.MONEY -> stringResource(R.string.widget_money_title)
    DashboardWidgetId.TASKS -> stringResource(R.string.widget_tasks_title)
    DashboardWidgetId.HABITS -> stringResource(R.string.widget_habits_title)
    DashboardWidgetId.CLOCK_TIMER -> stringResource(R.string.widget_clock_title)
    DashboardWidgetId.WATER_REMINDER -> stringResource(R.string.widget_water_title)
    DashboardWidgetId.SHORTS_BLOCKER -> stringResource(R.string.widget_blocker_title)
}

private fun widgetDisplayIcon(id: DashboardWidgetId): ImageVector = when (id) {
    DashboardWidgetId.MONEY -> Icons.Outlined.AccountBalanceWallet
    DashboardWidgetId.TASKS -> Icons.Outlined.TaskAlt
    DashboardWidgetId.HABITS -> Icons.Outlined.CheckCircle
    DashboardWidgetId.CLOCK_TIMER -> Icons.Outlined.Timer
    DashboardWidgetId.WATER_REMINDER -> Icons.Outlined.WaterDrop
    DashboardWidgetId.SHORTS_BLOCKER -> Icons.Outlined.Shield
}
