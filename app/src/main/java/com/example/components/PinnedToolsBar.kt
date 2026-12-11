package com.example.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.screens.tools.MydailyToolId
import com.example.theme.MydailyDimensions
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

@Composable
fun PinnedToolShortcutsBar(
    pinnedTools: List<MydailyToolId>,
    onToolClick: (MydailyToolId) -> Unit,
    onEditPinsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (pinnedTools.isEmpty()) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("pinned_shortcuts_bar"),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(
                thickness = 1.dp,
                color = MydailyTheme.semanticColors.hairlineBorder
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = MydailySpacing.lg, vertical = MydailySpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
            ) {
                pinnedTools.take(2).forEach { tool ->
                    val shortTitle = stringResource(tool.shortTitleRes)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = MydailyDimensions.minTouchTarget)
                            .alpha(if (tool.isImplemented) 1f else 0.6f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = tool.isImplemented) { onToolClick(tool) }
                            .testTag("pinned_shortcut_${tool.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = MydailyTheme.semanticColors.surfaceContainer,
                        border = BorderStroke(
                            MydailyDimensions.cardBorderWidth,
                            MydailyTheme.semanticColors.hairlineBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = tool.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = shortTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                IconButton(
                    onClick = onEditPinsClick,
                    modifier = Modifier.testTag("edit_pinned_tools_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PushPin,
                        contentDescription = stringResource(R.string.pinned_edit_cd),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
