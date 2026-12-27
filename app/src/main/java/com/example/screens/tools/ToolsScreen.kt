package com.example.screens.tools

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.components.MydailyDashboardCard
import com.example.components.ScreenHeader
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun ToolsScreen(
    toolCards: List<ToolCardPreviewItem>,
    onToolClick: (MydailyToolId) -> Unit,
    onOpenPinSheet: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        val horizontalMargin = if (maxWidth >= MydailyDimensions.widePhoneThreshold) {
            MydailySpacing.xl
        } else {
            MydailySpacing.lg
        }

        Column(
            modifier = Modifier
                .widthIn(max = MydailyDimensions.maxContentWidth)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = horizontalMargin, vertical = MydailySpacing.lg)
        ) {
            ScreenHeader(
                title = stringResource(R.string.tools_screen_title)
            ) {
                OutlinedButton(
                    onClick = onOpenPinSheet,
                    modifier = Modifier
                        .heightIn(min = MydailyDimensions.minTouchTarget)
                        .testTag("tools_pin_button"),
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    border = BorderStroke(1.dp, MydailyTheme.semanticColors.hairlineBorder)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_pin_tools),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))

            Column(verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)) {
                toolCards.forEach { item ->
                    ToolHubCard(
                        item = item,
                        onClick = if (item.id.isImplemented) {
                            { onToolClick(item.id) }
                        } else {
                            null
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(MydailySpacing.lg))
        }
    }
}

@Composable
private fun ToolHubCard(
    item: ToolCardPreviewItem,
    onClick: (() -> Unit)?
) {
    val isAvailable = item.id.isImplemented
    val semantic = MydailyTheme.semanticColors
    val (pillBg, pillFg) = if (!isAvailable) {
        semantic.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
    } else {
        when (item.badgeTone) {
            ToolBadgeTone.NEUTRAL -> semantic.surfaceContainer to MaterialTheme.colorScheme.onSurfaceVariant
            ToolBadgeTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
            ToolBadgeTone.SUCCESS -> semantic.successContainer to semantic.success
        }
    }
    val badgeText = if (isAvailable) {
        item.statusText
    } else {
        stringResource(R.string.tool_status_coming_soon)
    }

    MydailyDashboardCard(
        modifier = Modifier
            .alpha(if (isAvailable) 1f else 0.70f)
            .testTag("tool_hub_card_${item.id.name.lowercase()}"),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isAvailable) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            semantic.surfaceContainer
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.id.icon,
                    contentDescription = null,
                    tint = if (isAvailable) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(MydailySpacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(item.id.titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isAvailable) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(item.id.subtitleRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(MydailySpacing.sm))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pillBg
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelMedium,
                        color = pillFg,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            if (isAvailable) {
                Spacer(modifier = Modifier.width(MydailySpacing.sm))
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

fun sampleToolCards(): List<ToolCardPreviewItem> = listOf(
    ToolCardPreviewItem(
        id = MydailyToolId.INCOME_EXPENSE,
        statusText = "৳27,619.50",
        badgeTone = ToolBadgeTone.NEUTRAL
    ),
    ToolCardPreviewItem(
        id = MydailyToolId.TASK_MANAGER,
        statusText = "0 due today",
        badgeTone = ToolBadgeTone.PRIMARY
    ),
    ToolCardPreviewItem(
        id = MydailyToolId.TASBIH,
        statusText = "",
        badgeTone = ToolBadgeTone.PRIMARY
    ),
    ToolCardPreviewItem(
        id = MydailyToolId.HABIT_TRACKER,
        statusText = "",
        badgeTone = ToolBadgeTone.NEUTRAL
    ),
    ToolCardPreviewItem(
        id = MydailyToolId.CLOCK_TIMER,
        statusText = "",
        badgeTone = ToolBadgeTone.NEUTRAL
    ),
    ToolCardPreviewItem(
        id = MydailyToolId.SHORTS_BLOCKER,
        statusText = "",
        badgeTone = ToolBadgeTone.NEUTRAL
    ),
    ToolCardPreviewItem(
        id = MydailyToolId.WATER_REMINDER,
        statusText = "",
        badgeTone = ToolBadgeTone.NEUTRAL
    )
)
