package com.example.screens.tools

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Adjust
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.R

enum class MydailyToolId(
    @StringRes val titleRes: Int,
    @StringRes val shortTitleRes: Int,
    @StringRes val subtitleRes: Int,
    val icon: ImageVector,
    val isImplemented: Boolean
) {
    INCOME_EXPENSE(
        titleRes = R.string.tool_money_name,
        shortTitleRes = R.string.tool_money_short,
        subtitleRes = R.string.tool_money_subtitle,
        icon = Icons.Outlined.AccountBalanceWallet,
        isImplemented = true
    ),
    TASK_MANAGER(
        titleRes = R.string.tool_tasks_name,
        shortTitleRes = R.string.tool_tasks_short,
        subtitleRes = R.string.tool_tasks_subtitle,
        icon = Icons.Outlined.TaskAlt,
        isImplemented = true
    ),
    HABIT_TRACKER(
        titleRes = R.string.tool_habits_name,
        shortTitleRes = R.string.tool_habits_short,
        subtitleRes = R.string.tool_habits_subtitle,
        icon = Icons.Outlined.CheckCircle,
        isImplemented = false
    ),
    CLOCK_TIMER(
        titleRes = R.string.tool_clock_name,
        shortTitleRes = R.string.tool_clock_short,
        subtitleRes = R.string.tool_clock_subtitle,
        icon = Icons.Outlined.Timer,
        isImplemented = true
    ),
    SHORTS_BLOCKER(
        titleRes = R.string.tool_blocker_name,
        shortTitleRes = R.string.tool_blocker_short,
        subtitleRes = R.string.tool_blocker_subtitle,
        icon = Icons.Outlined.Shield,
        isImplemented = false
    ),
    WATER_REMINDER(
        titleRes = R.string.tool_water_name,
        shortTitleRes = R.string.tool_water_short,
        subtitleRes = R.string.tool_water_subtitle,
        icon = Icons.Outlined.WaterDrop,
        isImplemented = false
    ),
    TASBIH(
        titleRes = R.string.tool_tasbih_name,
        shortTitleRes = R.string.tool_tasbih_short,
        subtitleRes = R.string.tool_tasbih_subtitle,
        icon = Icons.Outlined.Adjust,
        isImplemented = true
    )
}

@Immutable
data class ToolCardPreviewItem(
    val id: MydailyToolId,
    val statusText: String,
    val badgeTone: ToolBadgeTone
)

enum class ToolBadgeTone {
    NEUTRAL,
    PRIMARY,
    SUCCESS
}

fun defaultPinnedTools(): List<MydailyToolId> = listOf(
    MydailyToolId.INCOME_EXPENSE,
    MydailyToolId.TASK_MANAGER
)
