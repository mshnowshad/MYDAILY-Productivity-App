package com.example.screens.tools.flip_clock.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.localization.WithActiveAppLanguage
import com.example.screens.tools.flip_clock.domain.ClockFontStyle
import com.example.screens.tools.flip_clock.domain.ClockTimeFormat
import com.example.screens.tools.flip_clock.ui.toDigitFontSpec
import com.example.theme.MydailySpacing
import com.example.theme.MydailyTheme

/**
 * Lightweight settings sheet for the Flip Clock module:
 * 1. 12-hour / 24-hour format selector
 * 2. Show / Hide Seconds toggle
 * 3. Font Style selector with live digit preview
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlipClockSettingsSheet(
    timeFormat: ClockTimeFormat,
    showSeconds: Boolean,
    fontStyle: ClockFontStyle,
    onSelectTimeFormat: (ClockTimeFormat) -> Unit,
    onToggleShowSeconds: (Boolean) -> Unit,
    onSelectFontStyle: (ClockFontStyle) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        WithActiveAppLanguage {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = MydailySpacing.xl)
                    .padding(bottom = MydailySpacing.xxl)
                    .testTag("flip_clock_settings_sheet")
            ) {
                Text(
                    text = stringResource(R.string.fc_settings_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(MydailySpacing.lg))

                // 1. Time Format (12-Hour / 24-Hour)
                Text(
                    text = stringResource(R.string.fc_settings_time_format_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(MydailySpacing.sm))

                val formatOptions = listOf(
                    ClockTimeFormat.HOUR_12 to R.string.fc_settings_format_12h,
                    ClockTimeFormat.HOUR_24 to R.string.fc_settings_format_24h
                )

                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    formatOptions.forEachIndexed { index, (format, labelRes) ->
                        SegmentedButton(
                            selected = (timeFormat == format),
                            onClick = { onSelectTimeFormat(format) },
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = formatOptions.size
                            ),
                            modifier = Modifier.testTag(
                                if (format == ClockTimeFormat.HOUR_12) {
                                    "flip_clock_format_12h"
                                } else {
                                    "flip_clock_format_24h"
                                }
                            )
                        ) {
                            Text(
                                text = stringResource(labelRes),
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(MydailySpacing.lg))
                HorizontalDivider(color = MydailyTheme.semanticColors.hairlineBorder)
                Spacer(modifier = Modifier.height(MydailySpacing.md))

                // 2. Show / Hide Seconds
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = MydailySpacing.md)
                    ) {
                        Text(
                            text = stringResource(R.string.fc_settings_show_seconds_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.fc_settings_show_seconds_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = showSeconds,
                        onCheckedChange = onToggleShowSeconds,
                        modifier = Modifier.testTag("flip_clock_show_seconds_switch")
                    )
                }

                Spacer(modifier = Modifier.height(MydailySpacing.lg))
                HorizontalDivider(color = MydailyTheme.semanticColors.hairlineBorder)
                Spacer(modifier = Modifier.height(MydailySpacing.md))

                // 3. Font Style
                Text(
                    text = stringResource(R.string.fc_settings_font_style_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(MydailySpacing.sm))

                Column(
                    verticalArrangement = Arrangement.spacedBy(MydailySpacing.sm)
                ) {
                    ClockFontStyle.entries.forEach { option ->
                        FontStyleOptionCard(
                            option = option,
                            isSelected = (fontStyle == option),
                            onClick = { onSelectFontStyle(option) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontStyleOptionCard(
    option: ClockFontStyle,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val fontSpec = remember(option) { option.toDigitFontSpec() }
    val previewSizeSp = when (option) {
        ClockFontStyle.ARIAL_BLACK -> 20.sp
        ClockFontStyle.OSWALD_BEBAS -> 27.sp
        ClockFontStyle.ROBOTO_INTER -> 22.sp
    }

    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    } else {
        MydailyTheme.semanticColors.surfaceContainer
    }
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MydailyTheme.semanticColors.hairlineBorder
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics {
                selected = isSelected
            }
            .testTag("flip_clock_font_${option.storageKey}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = MydailySpacing.md, vertical = MydailySpacing.sm + 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isSelected) {
                    Icons.Rounded.CheckCircle
                } else {
                    Icons.Outlined.RadioButtonUnchecked
                },
                contentDescription = null,
                tint = if (isSelected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(MydailySpacing.md))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(fontSpec.labelRes),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(fontSpec.subtitleRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(MydailySpacing.md))

            // Sample clock digits preview rendered in the option's exact font
            Text(
                text = stringResource(R.string.fc_font_preview_sample),
                style = TextStyle(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = fontSpec.fontWeight,
                    fontSize = previewSizeSp,
                    lineHeight = previewSizeSp,
                    letterSpacing = fontSpec.letterSpacing,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.testTag("flip_clock_font_preview_${option.storageKey}")
            )
        }
    }
}
