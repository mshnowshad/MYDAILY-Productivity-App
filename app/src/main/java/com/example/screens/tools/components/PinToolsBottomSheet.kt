package com.example.screens.tools.components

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.MydailyToolId
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PinToolsBottomSheet(
    pinnedTools: List<MydailyToolId>,
    onTogglePin: (MydailyToolId) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isAtLimit = pinnedTools.size >= 2

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = MaterialTheme.shapes.extraLarge,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("pin_tools_sheet")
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
                    text = stringResource(R.string.pin_sheet_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.pin_sheet_count_format, pinnedTools.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.pin_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isAtLimit) {
                Spacer(modifier = Modifier.height(MydailySpacing.sm))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MydailyTheme.semanticColors.surfaceContainer
                ) {
                    Text(
                        text = stringResource(R.string.pin_sheet_limit_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)) {
                MydailyToolId.entries.forEach { tool ->
                    val isPinned = tool in pinnedTools
                    val canToggle = isPinned || (tool.isImplemented && !isAtLimit)
                    PinToolOptionRow(
                        tool = tool,
                        isPinned = isPinned,
                        enabled = canToggle,
                        onClick = { onTogglePin(tool) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.xl))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                if (pinnedTools.isNotEmpty()) {
                    TextButton(
                        onClick = onClearAll,
                        modifier = Modifier
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .testTag("pin_clear_all_button")
                    ) {
                        Text(text = stringResource(R.string.pin_clear_all))
                    }
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = MydailyDimensions.minTouchTarget)
                        .testTag("pin_done_button"),
                    shape = CircleShape
                ) {
                    Text(text = stringResource(R.string.customize_done))
                }
            }
        }
        }
    }
}

@Composable
private fun PinToolOptionRow(
    tool: MydailyToolId,
    isPinned: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isAvailable = tool.isImplemented
    Surface(
        modifier = Modifier.alpha(if (isAvailable || isPinned) 1f else 0.65f),
        shape = MaterialTheme.shapes.small,
        color = if (isPinned) {
            MaterialTheme.colorScheme.surface
        } else {
            MydailyTheme.semanticColors.surfaceContainer
        },
        border = BorderStroke(
            1.dp,
            if (isPinned) MaterialTheme.colorScheme.primary else MydailyTheme.semanticColors.hairlineBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MydailySpacing.md, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = tool.icon,
                contentDescription = null,
                tint = if (isPinned) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(MydailySpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(tool.titleRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!isAvailable) {
                    Text(
                        text = stringResource(R.string.tool_status_coming_soon),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(MydailySpacing.sm))
            OutlinedButton(
                onClick = onClick,
                enabled = enabled,
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("pin_toggle_${tool.name.lowercase()}"),
                shape = CircleShape,
                border = BorderStroke(
                    1.dp,
                    if (isPinned) MaterialTheme.colorScheme.primary else MydailyTheme.semanticColors.hairlineBorder
                )
            ) {
                Icon(
                    imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(
                        if (isPinned) {
                            R.string.pin_action_unpin
                        } else if (!isAvailable) {
                            R.string.tool_status_coming_soon
                        } else {
                            R.string.pin_action_pin
                        }
                    ),
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}
