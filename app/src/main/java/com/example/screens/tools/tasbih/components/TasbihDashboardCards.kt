package com.example.screens.tools.tasbih.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.components.CardHeaderRow
import com.example.components.MydailyDashboardCard
import com.example.screens.tools.tasbih.TasbihItemUiModel
import com.example.screens.tools.tasbih.data.TasbihDailySummary
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TasbihTodayOverviewCard(
    todayTotalCounts: Long,
    todayCompletedSessions: Int,
    todaySessionCount: Int,
    activeSessionsCount: Int,
    recentDailySummaries: List<TasbihDailySummary>,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val completionFraction = if (todaySessionCount > 0) {
        (todayCompletedSessions.toFloat() / todaySessionCount.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val trailingBadge = if (activeSessionsCount > 0) {
        stringResource(R.string.tasbih_overview_active_badge_format, activeSessionsCount)
    } else {
        val percent = (completionFraction * 100f).toInt()
        stringResource(R.string.tasbih_overview_percent_format, percent)
    }

    MydailyDashboardCard(modifier = modifier.testTag("tasbih_overview_card")) {
        CardHeaderRow(
            icon = Icons.Outlined.Adjust,
            title = stringResource(R.string.tasbih_overview_title),
            trailingText = trailingBadge,
            showChevron = false
        )

        Spacer(modifier = Modifier.height(MydailySpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
        ) {
            OverviewStatTile(
                icon = Icons.Outlined.Adjust,
                label = stringResource(R.string.tasbih_overview_counts_label),
                value = todayTotalCounts.toString(),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.weight(1.15f)
            )
            OverviewStatTile(
                icon = Icons.Outlined.CheckCircle,
                label = stringResource(R.string.tasbih_overview_completed_label),
                value = todayCompletedSessions.toString(),
                containerColor = semantic.successContainer,
                contentColor = semantic.success,
                modifier = Modifier.weight(1f)
            )
            OverviewStatTile(
                icon = Icons.Outlined.History,
                label = stringResource(R.string.tasbih_overview_sessions_label),
                value = todaySessionCount.toString(),
                containerColor = semantic.surfaceContainer,
                contentColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(MydailySpacing.sm))

        LinearProgressIndicator(
            progress = { completionFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = if (completionFraction >= 1f && todaySessionCount > 0) {
                semantic.success
            } else {
                MaterialTheme.colorScheme.primary
            },
            trackColor = semantic.surfaceContainer,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun OverviewStatTile(
    icon: ImageVector,
    label: String,
    value: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor.copy(alpha = 0.72f),
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TasbihItemCard(
    item: TasbihItemUiModel,
    onToggleFavorite: () -> Unit,
    onEditClick: () -> Unit,
    onStartWithTarget: (target: Int) -> Unit,
    onCustomTargetClick: () -> Unit,
    onContinueClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "tasbih_item"
) {
    val entity = item.entity
    val semantic = MydailyTheme.semanticColors

    MydailyDashboardCard(
        modifier = modifier.testTag("${testTagPrefix}_${entity.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entity.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!entity.arabicText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(MydailySpacing.sm))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(semantic.surfaceContainer)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                text = entity.arabicText,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    textDirection = TextDirection.Rtl
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFavorite,
                    modifier = Modifier
                        .size(MydailyDimensions.minTouchTarget)
                        .testTag("${testTagPrefix}_fav_${entity.id}")
                ) {
                    Icon(
                        imageVector = if (entity.isFavorite) {
                            Icons.Outlined.Favorite
                        } else {
                            Icons.Outlined.FavoriteBorder
                        },
                        contentDescription = stringResource(
                            if (entity.isFavorite) {
                                R.string.tasbih_favorite_remove_cd
                            } else {
                                R.string.tasbih_favorite_add_cd
                            },
                            entity.name
                        ),
                        tint = if (entity.isFavorite) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        modifier = Modifier.size(22.dp)
                    )
                }
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier
                        .size(MydailyDimensions.minTouchTarget)
                        .testTag("${testTagPrefix}_edit_${entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = stringResource(R.string.tasbih_edit_cd, entity.name),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(MydailySpacing.sm))

        val activeSession = item.activeSession
        if (activeSession != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = stringResource(
                                R.string.tasbih_active_progress_format,
                                activeSession.currentCount,
                                activeSession.selectedTarget
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            maxLines = 1
                        )
                    }
                    if (item.todayCount > 0L) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.successContainer
                        ) {
                            Text(
                                text = stringResource(R.string.tasbih_today_progress_format, item.todayCount),
                                style = MaterialTheme.typography.labelMedium,
                                color = semantic.success,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(MydailySpacing.sm))

                Button(
                    onClick = onContinueClick,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier
                        .heightIn(min = MydailyDimensions.minTouchTarget)
                        .testTag("${testTagPrefix}_continue_${entity.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.tasbih_action_continue),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.xs)
            ) {
                QuickTargetChip(
                    label = stringResource(R.string.tasbih_target_option_33),
                    emphasized = true,
                    onClick = { onStartWithTarget(33) },
                    testTag = "${testTagPrefix}_target_33_${entity.id}",
                    modifier = Modifier.weight(1f)
                )
                QuickTargetChip(
                    label = stringResource(R.string.tasbih_target_option_100),
                    emphasized = false,
                    onClick = { onStartWithTarget(100) },
                    testTag = "${testTagPrefix}_target_100_${entity.id}",
                    modifier = Modifier.weight(1f)
                )
                QuickTargetChip(
                    label = stringResource(R.string.tasbih_target_chip_custom),
                    emphasized = false,
                    onClick = onCustomTargetClick,
                    testTag = "${testTagPrefix}_target_custom_${entity.id}",
                    modifier = Modifier.weight(1.25f)
                )
            }
        }
    }
}

@Composable
private fun QuickTargetChip(
    label: String,
    emphasized: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors
    val chipShape = CircleShape

    // Reserve at least 48dp touch height while keeping the visible pill slim and uncluttered.
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .heightIn(min = MydailyDimensions.minTouchTarget)
            .clip(chipShape)
            .clickable(
                role = Role.Button,
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            shape = chipShape,
            color = if (emphasized) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                semantic.surfaceContainer
            },
            border = BorderStroke(
                width = 1.dp,
                color = if (emphasized) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                } else {
                    semantic.hairlineBorder
                }
            )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontFeatureSettings = "tnum"
                    ),
                    color = if (emphasized) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
