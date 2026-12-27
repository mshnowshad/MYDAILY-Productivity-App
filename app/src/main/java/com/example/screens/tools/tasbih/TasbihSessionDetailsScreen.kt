package com.example.screens.tools.tasbih

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.components.MydailyDashboardCard
import com.example.components.SectionHeader
import com.example.screens.tools.tasbih.data.TasbihSessionEntity
import com.example.screens.tools.tasbih.data.TasbihSessionStatus
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun TasbihSessionDetailsScreen(
    session: TasbihSessionEntity?,
    isLoading: Boolean,
    onContinueSession: (sessionId: String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val semantic = MydailyTheme.semanticColors

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("tasbih_details_screen"),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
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

            Column(
                modifier = Modifier
                    .widthIn(max = MydailyDimensions.maxContentWidth)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = horizontalMargin, vertical = MydailySpacing.md),
                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier
                            .size(MydailyDimensions.minTouchTarget)
                            .testTag("tasbih_details_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(R.string.tasbih_back_cd),
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Spacer(modifier = Modifier.width(MydailySpacing.xs))
                    Text(
                        text = stringResource(R.string.tasbih_details_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                when {
                    isLoading -> {
                        MydailyDashboardCard(modifier = Modifier.testTag("tasbih_details_loading")) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = MydailySpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(MydailySpacing.md)
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = stringResource(R.string.tasbih_details_loading),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    session == null -> {
                        MydailyDashboardCard(modifier = Modifier.testTag("tasbih_details_not_found")) {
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
                                    text = stringResource(R.string.tasbih_details_not_found),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(MydailySpacing.xs))
                                Button(
                                    onClick = onBackClick,
                                    shape = CircleShape,
                                    modifier = Modifier.heightIn(min = MydailyDimensions.minTouchTarget)
                                ) {
                                    Text(stringResource(R.string.tasbih_back_cd))
                                }
                            }
                        }
                    }

                    else -> {
                        val status = TasbihSessionStatus.fromName(session.status)
                        val isActive = status == TasbihSessionStatus.ACTIVE
                        val isPartialComplete = status == TasbihSessionStatus.COMPLETED &&
                            session.currentCount < session.selectedTarget
                        val progress = if (session.selectedTarget > 0) {
                            (session.currentCount.toFloat() / session.selectedTarget.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        if (!isActive) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.surfaceContainer,
                                border = BorderStroke(1.dp, semantic.hairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tasbih_details_read_only_banner")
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

                        MydailyDashboardCard {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = session.tasbihNameSnapshot,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("tasbih_details_name")
                                    )
                                    Spacer(modifier = Modifier.width(MydailySpacing.sm))
                                    TasbihSessionStatusBadge(status = status)
                                }

                                if (!session.arabicTextSnapshot.isNullOrBlank()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(semantic.surfaceContainer)
                                            .padding(horizontal = 14.dp, vertical = 12.dp)
                                    ) {
                                        CompositionLocalProvider(
                                            LocalLayoutDirection provides LayoutDirection.Rtl
                                        ) {
                                            Text(
                                                text = session.arabicTextSnapshot,
                                                style = MaterialTheme.typography.headlineMedium.copy(
                                                    textDirection = TextDirection.Rtl,
                                                    lineHeight = 36.sp
                                                ),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .testTag("tasbih_details_arabic")
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = stringResource(
                                            R.string.tasbih_counter_progress_format,
                                            session.currentCount,
                                            session.selectedTarget
                                        ),
                                        style = MaterialTheme.typography.headlineSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = if (status == TasbihSessionStatus.COMPLETED) {
                                            semantic.success
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.testTag("tasbih_details_count")
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_counter_locked_target),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(8.dp)
                                        .clip(CircleShape),
                                    color = if (status == TasbihSessionStatus.COMPLETED) {
                                        semantic.success
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    trackColor = semantic.surfaceContainer,
                                    strokeCap = StrokeCap.Round
                                )

                                if (isPartialComplete) {
                                    Text(
                                        text = stringResource(
                                            R.string.tasbih_details_partial_note,
                                            session.currentCount,
                                            session.selectedTarget
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        if (session.tasbihId == null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.surfaceContainer,
                                border = BorderStroke(1.dp, semantic.hairlineBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tasbih_details_deleted_note")
                            ) {
                                Row(
                                    modifier = Modifier.padding(MydailySpacing.md),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = stringResource(R.string.tasbih_details_deleted_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        SectionHeader(title = stringResource(R.string.tasbih_details_section_info))

                        MydailyDashboardCard {
                            val statusLabel = when (status) {
                                TasbihSessionStatus.ACTIVE -> stringResource(R.string.tasbih_counter_status_active)
                                TasbihSessionStatus.COMPLETED -> stringResource(R.string.tasbih_counter_status_completed)
                                TasbihSessionStatus.RESET -> stringResource(R.string.tasbih_counter_status_reset)
                            }
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_status),
                                value = statusLabel
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = MydailySpacing.sm),
                                color = semantic.hairlineBorder
                            )
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_count),
                                value = stringResource(
                                    R.string.tasbih_counter_progress_format,
                                    session.currentCount,
                                    session.selectedTarget
                                )
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = MydailySpacing.sm),
                                color = semantic.hairlineBorder
                            )
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_target),
                                value = session.selectedTarget.toString()
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = MydailySpacing.sm),
                                color = semantic.hairlineBorder
                            )
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_date),
                                value = TasbihHistoryHelper.formatSessionDateLabel(session.sessionDate)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = MydailySpacing.sm),
                                color = semantic.hairlineBorder
                            )
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_started),
                                value = TasbihHistoryHelper.formatDateTime(session.startedAt)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = MydailySpacing.sm),
                                color = semantic.hairlineBorder
                            )
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_completed),
                                value = session.completedAt?.let {
                                    TasbihHistoryHelper.formatDateTime(it)
                                } ?: stringResource(R.string.tasbih_details_not_completed_yet)
                            )
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = MydailySpacing.sm),
                                color = semantic.hairlineBorder
                            )
                            DetailFieldRow(
                                label = stringResource(R.string.tasbih_details_label_updated),
                                value = TasbihHistoryHelper.formatDateTime(session.updatedAt)
                            )
                        }

                        if (isActive) {
                            Spacer(modifier = Modifier.height(MydailySpacing.xs))
                            Button(
                                onClick = { onContinueSession(session.id) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .testTag("tasbih_details_continue_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.tasbih_details_continue_button),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailFieldRow(
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(MydailySpacing.md))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f)
        )
    }
}
